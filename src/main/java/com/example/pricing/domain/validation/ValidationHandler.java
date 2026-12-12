package com.example.pricing.domain.validation;

import com.example.pricing.domain.model.CartContext;

public abstract class ValidationHandler {
    private final ValidationHandler next;

    protected ValidationHandler(ValidationHandler next) {
        this.next = next;
    }

    public final CartContext validate(CartContext context) {
        CartContext checked = handle(context);
        return next == null ? checked : next.validate(checked);
    }

    protected abstract CartContext handle(CartContext context);
}
