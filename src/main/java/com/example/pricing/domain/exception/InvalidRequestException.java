package com.example.pricing.domain.exception;

public final class InvalidRequestException extends DomainException {
    public InvalidRequestException(String message) {
        super("INVALID_REQUEST", message);
    }
}
