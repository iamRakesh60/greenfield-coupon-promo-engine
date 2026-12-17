package com.promoengine.promo.repository;

import com.promoengine.promo.model.PromoCode;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Repository
public class PromoCodeRepository {

    private final ConcurrentMap<String, PromoCode> codes = new ConcurrentHashMap<>();

    /** Returns false, leaving the existing code untouched, if the code is already taken. */
    public boolean saveIfAbsent(PromoCode promo) {
        return codes.putIfAbsent(promo.getCode(), promo) == null;
    }

    public Optional<PromoCode> findByCode(String code) {
        return Optional.ofNullable(codes.get(code));
    }
}
