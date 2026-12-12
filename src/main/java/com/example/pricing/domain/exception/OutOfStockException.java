package com.example.pricing.domain.exception;

public final class OutOfStockException extends DomainException {
    public OutOfStockException(String sku) {
        super("OUT_OF_STOCK", "Insufficient stock for " + sku + ".");
    }
}
