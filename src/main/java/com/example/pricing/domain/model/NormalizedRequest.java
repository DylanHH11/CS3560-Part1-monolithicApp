package com.example.pricing.domain.model;

import com.example.pricing.domain.exception.InvalidRequestException;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public record NormalizedRequest(String requestId, String customerId, List<CartLine> items,
                                String promoCode, boolean giftWrap, boolean expressShipping) {
    public NormalizedRequest {
        items = List.copyOf(items);
    }

    public static NormalizedRequest from(QuoteCommand command) {
        if (command == null) {
            throw new InvalidRequestException("A quote request is required.");
        }
        String requestId = requiredId(command.requestId(), "requestId");
        String customerId = requiredId(command.customerId(), "customerId");
        if (command.items() == null || command.items().isEmpty()) {
            throw new InvalidRequestException("At least one cart item is required.");
        }

        Map<String, Long> quantities = new TreeMap<>();
        for (CartLine line : command.items()) {
            if (line == null || line.itemId() == null || line.itemId().isBlank()) {
                throw new InvalidRequestException("Each cart line requires an itemId.");
            }
            if (line.quantity() < 1 || line.quantity() > 100) {
                throw new InvalidRequestException("Each quantity must be between 1 and 100.");
            }
            quantities.merge(line.itemId(), line.quantity(), Math::addExact);
        }
        List<CartLine> items = quantities.entrySet().stream()
                .map(entry -> new CartLine(entry.getKey(), entry.getValue()))
                .toList();
        String promo = command.promoCode();
        promo = promo == null || promo.isBlank() ? null : promo.strip();
        return new NormalizedRequest(requestId, customerId, items, promo,
                command.giftWrap(), command.expressShipping());
    }

    private static String requiredId(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new InvalidRequestException(field + " is required.");
        }
        return value.strip();
    }
}
