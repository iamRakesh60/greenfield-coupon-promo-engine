package com.promoengine.checkout.controller;

import com.promoengine.checkout.client.PromoClient;
import com.promoengine.checkout.client.Redemption;
import com.promoengine.checkout.dto.CheckoutRequest;
import com.promoengine.checkout.dto.CheckoutResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Simulated checkout: the only step that matters here is redeeming the code, so no order is stored. */
@RestController
@RequestMapping("/checkout")
public class CheckoutController {

    private final PromoClient promoClient;

    public CheckoutController(PromoClient promoClient) {
        this.promoClient = promoClient;
    }

    @PostMapping
    public CheckoutResponse checkout(@Valid @RequestBody CheckoutRequest request) {
        Redemption redemption = promoClient.redeem(request.promoCode(), request.userId(), request.orderId());
        return new CheckoutResponse(
                redemption.orderId(), redemption.userId(), redemption.code(), redemption.redeemedAt());
    }
}
