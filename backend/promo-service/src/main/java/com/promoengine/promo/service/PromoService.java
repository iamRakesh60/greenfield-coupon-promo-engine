package com.promoengine.promo.service;

import com.promoengine.promo.exception.PromoException;
import com.promoengine.promo.exception.PromoException.Reason;
import com.promoengine.promo.model.PromoCode;
import com.promoengine.promo.model.RedemptionResult;
import com.promoengine.promo.repository.PromoCodeRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Locale;

@Service
public class PromoService {

    private final PromoCodeRepository repository;

    public PromoService(PromoCodeRepository repository) {
        this.repository = repository;
    }

    public PromoCode create(String code, int maxRedemptions, boolean active) {
        PromoCode promo = new PromoCode(normalize(code), maxRedemptions, active);
        if (!repository.saveIfAbsent(promo)) {
            throw new PromoException(Reason.CODE_ALREADY_EXISTS, "Code " + promo.getCode() + " already exists");
        }
        return promo;
    }

    public PromoCode get(String code) {
        String normalized = normalize(code);
        return repository.findByCode(normalized)
                .orElseThrow(() -> new PromoException(Reason.CODE_NOT_FOUND, "Code " + normalized + " does not exist"));
    }

    public RedemptionResult redeem(String code, String userId, String orderId) {
        return get(code).redeem(userId, orderId, Instant.now());
    }

    /** Shoppers type codes by hand, so "save50" and "SAVE50" are the same code. */
    private static String normalize(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }
}
