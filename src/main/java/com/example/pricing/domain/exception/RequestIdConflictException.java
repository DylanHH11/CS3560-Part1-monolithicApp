package com.example.pricing.domain.exception;

public final class RequestIdConflictException extends DomainException {
    public RequestIdConflictException() {
        super("REQUEST_ID_CONFLICT", "Request ID already used for different data.");
    }
}
