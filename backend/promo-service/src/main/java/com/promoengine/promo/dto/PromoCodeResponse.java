package com.promoengine.promo.dto;

import com.promoengine.promo.model.PromoCode;

public record PromoCodeResponse(
        String code, int maxRedemptions, int currentRedemptions, int remaining, boolean active) {

    public static PromoCodeResponse from(PromoCode promo) {
        // Read once so current + remaining always add up to the maximum.
        int current = promo.getCurrentRedemptions();
        return new PromoCodeResponse(promo.getCode(), promo.getMaxRedemptions(), current,
                promo.getMaxRedemptions() - current, promo.isActive());
    }
}
