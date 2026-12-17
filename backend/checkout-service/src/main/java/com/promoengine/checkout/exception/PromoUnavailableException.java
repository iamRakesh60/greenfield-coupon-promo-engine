package com.promoengine.checkout.exception;

/** No usable answer from the promo service. The code may or may not have been redeemed. */
public class PromoUnavailableException extends RuntimeException {

    public PromoUnavailableException(Throwable cause) {
        super("Promo service did not respond. Retry with the same orderId; the code will not be used twice.", cause);
    }
}
