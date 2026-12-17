package com.promoengine.checkout.client;

import com.promoengine.checkout.config.PromoClientProperties;
import com.promoengine.checkout.dto.ApiError;
import com.promoengine.checkout.exception.PromoRejectedException;
import com.promoengine.checkout.exception.PromoUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.util.Map;

/**
 * Calls the promo service over HTTP. Every call is bounded by timeouts, and a
 * call with no usable answer is retried. Retrying is safe because the promo
 * service treats the same user and order as one redemption.
 */
@Component
public class PromoClient {

    private static final Logger log = LoggerFactory.getLogger(PromoClient.class);

    private final RestClient restClient;
    private final int maxAttempts;

    public PromoClient(RestClient.Builder builder, PromoClientProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(properties.connectTimeout())
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.readTimeout());

        this.restClient = builder.baseUrl(properties.baseUrl()).requestFactory(requestFactory).build();
        this.maxAttempts = properties.maxAttempts();
    }

    public Redemption redeem(String code, String userId, String orderId) {
        RestClientException lastFailure = null;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                return restClient.post()
                        .uri("/promo-codes/{code}/redeem", code)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of("userId", userId, "orderId", orderId))
                        .retrieve()
                        .body(Redemption.class);
            } catch (HttpClientErrorException e) {
                // 4xx is a final decision by the promo service, not a failure.
                throw new PromoRejectedException(e.getStatusCode(), readError(e));
            } catch (RestClientException e) {
                // Timeout, connection failure, 5xx or an unreadable response.
                log.warn("Promo call failed for order {} (attempt {}/{}): {}",
                        orderId, attempt, maxAttempts, e.getMessage());
                lastFailure = e;
            }
        }
        throw new PromoUnavailableException(lastFailure);
    }

    private static ApiError readError(HttpClientErrorException e) {
        try {
            ApiError error = e.getResponseBodyAs(ApiError.class);
            if (error != null && error.error() != null) {
                return error;
            }
        } catch (RestClientException ignored) {
            // Not the promo service's error format; fall through to a generic one.
        }
        return new ApiError("PROMO_REJECTED", "Promo service rejected the request");
    }
}
