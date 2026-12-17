package com.promoengine.checkout.client;

import java.time.Instant;

/** The promo service's redeem response. Kept separate from its own classes: only the JSON is shared. */
public record Redemption(String code, String userId, String orderId, Instant redeemedAt) {
}
