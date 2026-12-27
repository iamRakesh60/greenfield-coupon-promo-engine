package com.restro.reservation.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/**
 * Talks to the SMS provider to notify a party their table is ready.
 * Backed in this environment by an internal mock endpoint with variable
 * latency, to simulate a third-party integration that isn't always fast.
 */
@Component
public class SmsNotificationClient {

    private final RestTemplate restTemplate;
    private final String baseUrl;

    public SmsNotificationClient(RestTemplate restTemplate,
                                  @Value("${sms.notify.base-url}") String baseUrl) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
    }

    public void notifyParty(long partyId) {
        String url = baseUrl + "/internal/sms-notify/" + partyId;
        restTemplate.getForObject(url, SmsNotifyResponse.class);
    }

    public record SmsNotifyResponse(long partyId, boolean sent, long latencyMs) {
    }
}
