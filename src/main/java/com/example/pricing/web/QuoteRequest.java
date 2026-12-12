package com.example.pricing.web;

import com.example.pricing.domain.exception.InvalidRequestException;
import com.example.pricing.domain.model.CartLine;
import com.example.pricing.domain.model.QuoteCommand;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;

public record QuoteRequest(String requestId, String customerId, List<CartItemRequest> items,
                           String promoCode, JsonNode giftWrap, JsonNode expressShipping) {
    QuoteCommand toCommand() {
        List<CartLine> lines = new ArrayList<>();
        if (items == null) {
            throw new InvalidRequestException("At least one cart item is required.");
        }
        for (CartItemRequest item : items) {
            if (item == null) {
                throw new InvalidRequestException("Cart items cannot be null.");
            }
            lines.add(item.toLine());
        }
        return new QuoteCommand(requestId, customerId, lines, promoCode,
                flag(giftWrap, "giftWrap"), flag(expressShipping, "expressShipping"));
    }

    private static boolean flag(JsonNode value, String name) {
        // Jackson supplies Java null for omission and NullNode for explicit JSON null.
        if (value == null) {
            return false;
        }
        if (!value.isBoolean()) {
            throw new InvalidRequestException(name + " must be a boolean.");
        }
        return value.booleanValue();
    }
}
