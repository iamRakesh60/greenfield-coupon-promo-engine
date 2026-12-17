package com.promoengine.promo.model;

/**
 * @param replayed true when this user and order had already redeemed the code,
 *                 so nothing was consumed by this call
 */
public record RedemptionResult(Redemption redemption, boolean replayed) {
}
