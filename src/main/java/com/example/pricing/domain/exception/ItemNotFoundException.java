package com.example.pricing.domain.exception;

public final class ItemNotFoundException extends DomainException {
    public ItemNotFoundException(String sku) {
        super("ITEM_NOT_FOUND", "Unknown catalog item " + sku + ".");
    }
}
