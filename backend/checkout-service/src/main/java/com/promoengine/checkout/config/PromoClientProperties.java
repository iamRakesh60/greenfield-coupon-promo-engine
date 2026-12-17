package com.promoengine.checkout.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("promo")
public record PromoClientProperties(
        String baseUrl, Duration connectTimeout, Duration readTimeout, int maxAttempts) {
}
