package com.promoengine.checkout.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** The caller owns orderId and must reuse it when retrying, so a retry is never a second redemption. */
public record CheckoutRequest(
        @NotBlank String userId,
        @NotBlank String orderId,
        @NotNull @Pattern(regexp = "[A-Za-z0-9_-]{1,40}", message = "must be 1-40 letters, digits, '-' or '_'")
        String promoCode) {
}
