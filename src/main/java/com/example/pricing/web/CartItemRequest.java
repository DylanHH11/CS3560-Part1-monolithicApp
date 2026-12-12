package com.example.pricing.web;

import com.example.pricing.domain.exception.InvalidRequestException;
import com.example.pricing.domain.model.CartLine;

public record CartItemRequest(String itemId, Integer quantity) {
    CartLine toLine() {
        if (quantity == null) {
            throw new InvalidRequestException("Each cart line requires a quantity.");
        }
        return new CartLine(itemId, quantity);
    }
}
