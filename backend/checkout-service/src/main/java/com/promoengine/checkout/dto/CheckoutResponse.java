package com.promoengine.checkout.dto;

import java.time.Instant;

public record CheckoutResponse(String orderId, String userId, String promoCode, Instant redeemedAt) {
}
