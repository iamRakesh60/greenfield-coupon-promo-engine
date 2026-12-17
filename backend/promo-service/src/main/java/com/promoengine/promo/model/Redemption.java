package com.promoengine.promo.model;

import java.time.Instant;

public record Redemption(String code, String userId, String orderId, Instant redeemedAt) {
}
