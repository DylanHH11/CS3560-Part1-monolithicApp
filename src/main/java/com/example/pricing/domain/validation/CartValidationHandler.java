package com.example.pricing.domain.validation;

import com.example.pricing.domain.exception.InvalidRequestException;
import com.example.pricing.domain.model.CartContext;
import com.example.pricing.domain.model.CartLine;

public final class CartValidationHandler extends ValidationHandler {
    public CartValidationHandler(ValidationHandler next) {
        super(next);
    }

    @Override
    protected CartContext handle(CartContext context) {
        if (context.request().items().isEmpty()) {
            throw new InvalidRequestException("At least one cart item is required.");
        }

        String previous = null;
        for (CartLine line : context.request().items()) {
            if (line.itemId() == null || line.itemId().isBlank() || line.quantity() < 1
                    || (previous != null && previous.compareTo(line.itemId()) >= 0)) {
                throw new InvalidRequestException("Normalized cart lines must be valid, unique, and sorted.");
            }
            previous = line.itemId();
        }
        return context;
    }
}
