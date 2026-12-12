package com.example.pricing.domain.exception;

public final class InvalidPromoException extends DomainException {
    public InvalidPromoException() {
        super("INVALID_PROMO", "Promotional code is invalid or ineligible.");
    }
}
