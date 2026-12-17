package com.promoengine.promo.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

/** {@code active} is optional and defaults to true. */
public record CreatePromoCodeRequest(
        @NotNull @Pattern(regexp = "[A-Za-z0-9_-]{1,40}", message = "must be 1-40 letters, digits, '-' or '_'")
        String code,
        @NotNull @Positive Integer maxRedemptions,
        Boolean active) {
}
