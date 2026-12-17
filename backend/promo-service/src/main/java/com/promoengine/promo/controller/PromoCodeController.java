package com.promoengine.promo.controller;

import com.promoengine.promo.dto.CreatePromoCodeRequest;
import com.promoengine.promo.dto.PromoCodeResponse;
import com.promoengine.promo.dto.RedeemRequest;
import com.promoengine.promo.model.PromoCode;
import com.promoengine.promo.model.Redemption;
import com.promoengine.promo.model.RedemptionResult;
import com.promoengine.promo.service.PromoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/promo-codes")
public class PromoCodeController {

    private final PromoService promoService;

    public PromoCodeController(PromoService promoService) {
        this.promoService = promoService;
    }

    @PostMapping
    public ResponseEntity<PromoCodeResponse> create(@Valid @RequestBody CreatePromoCodeRequest request) {
        boolean active = request.active() == null || request.active();
        PromoCode promo = promoService.create(request.code(), request.maxRedemptions(), active);
        return ResponseEntity.created(URI.create("/promo-codes/" + promo.getCode()))
                .body(PromoCodeResponse.from(promo));
    }

    @GetMapping("/{code}")
    public PromoCodeResponse get(@PathVariable String code) {
        return PromoCodeResponse.from(promoService.get(code));
    }

    /** 201 when a redemption is recorded, 200 when the same user and order is repeated. */
    @PostMapping("/{code}/redeem")
    public ResponseEntity<Redemption> redeem(@PathVariable String code, @Valid @RequestBody RedeemRequest request) {
        RedemptionResult result = promoService.redeem(code, request.userId(), request.orderId());
        return ResponseEntity.status(result.replayed() ? HttpStatus.OK : HttpStatus.CREATED)
                .body(result.redemption());
    }
}
