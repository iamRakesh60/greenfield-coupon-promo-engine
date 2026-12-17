package com.promoengine.promo.model;

import com.promoengine.promo.exception.PromoException;
import com.promoengine.promo.exception.PromoException.Reason;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * A promo code and the redemptions made against it.
 *
 * Both limits (total cap, once per user) have to be checked and applied as one
 * step, so every access to the redemptions goes through this object's monitor.
 * The lock is per code: traffic on one code never blocks another.
 */
public class PromoCode {

    private final String code;
    private final int maxRedemptions;
    private final boolean active;

    // Also the source of the redemption count, so the two can never disagree.
    private final Map<String, Redemption> redemptionsByUser = new HashMap<>();

    public PromoCode(String code, int maxRedemptions, boolean active) {
        this.code = code;
        this.maxRedemptions = maxRedemptions;
        this.active = active;
    }

    public synchronized RedemptionResult redeem(String userId, String orderId, Instant now) {
        // Checked first: a retry of a successful redemption must still succeed
        // even if the code has sold out in the meantime.
        Redemption existing = redemptionsByUser.get(userId);
        if (existing != null) {
            if (existing.orderId().equals(orderId)) {
                return new RedemptionResult(existing, true);
            }
            throw new PromoException(Reason.ALREADY_REDEEMED,
                    "User has already redeemed code " + code + " on another order");
        }
        if (!active) {
            throw new PromoException(Reason.CODE_INACTIVE, "Code " + code + " is not active");
        }
        if (redemptionsByUser.size() >= maxRedemptions) {
            throw new PromoException(Reason.CODE_EXHAUSTED, "Code " + code + " has no redemptions left");
        }

        Redemption redemption = new Redemption(code, userId, orderId, now);
        redemptionsByUser.put(userId, redemption);
        return new RedemptionResult(redemption, false);
    }

    public synchronized int getCurrentRedemptions() {
        return redemptionsByUser.size();
    }

    public String getCode() {
        return code;
    }

    public int getMaxRedemptions() {
        return maxRedemptions;
    }

    public boolean isActive() {
        return active;
    }
}
