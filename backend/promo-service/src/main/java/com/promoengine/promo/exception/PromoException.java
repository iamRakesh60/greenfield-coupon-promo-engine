package com.promoengine.promo.exception;

import org.springframework.http.HttpStatus;

/** A request the promo service understood but refused, with a stable reason for clients. */
public class PromoException extends RuntimeException {

    public enum Reason {
        CODE_NOT_FOUND(HttpStatus.NOT_FOUND),
        CODE_ALREADY_EXISTS(HttpStatus.CONFLICT),
        CODE_INACTIVE(HttpStatus.CONFLICT),
        CODE_EXHAUSTED(HttpStatus.CONFLICT),
        ALREADY_REDEEMED(HttpStatus.CONFLICT);

        private final HttpStatus status;

        Reason(HttpStatus status) {
            this.status = status;
        }

        public HttpStatus status() {
            return status;
        }
    }

    private final Reason reason;

    public PromoException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }
}
