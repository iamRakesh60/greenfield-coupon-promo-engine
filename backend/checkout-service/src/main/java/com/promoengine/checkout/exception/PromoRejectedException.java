package com.promoengine.checkout.exception;

import com.promoengine.checkout.dto.ApiError;
import org.springframework.http.HttpStatusCode;

/** The promo service answered, and the answer was no. Retrying will not help. */
public class PromoRejectedException extends RuntimeException {

    private final HttpStatusCode status;
    private final ApiError error;

    public PromoRejectedException(HttpStatusCode status, ApiError error) {
        super(error.message());
        this.status = status;
        this.error = error;
    }

    public HttpStatusCode getStatus() {
        return status;
    }

    public ApiError getError() {
        return error;
    }
}
