package com.promoengine.promo.dto;

import jakarta.validation.constraints.NotBlank;

public record RedeemRequest(@NotBlank String userId, @NotBlank String orderId) {
}
