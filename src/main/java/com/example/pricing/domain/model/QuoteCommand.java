package com.example.pricing.domain.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public record QuoteCommand(String requestId, String customerId, List<CartLine> items,
                           String promoCode, boolean giftWrap, boolean expressShipping) {
    public QuoteCommand {
        if (items != null) {
            items = Collections.unmodifiableList(new ArrayList<>(items));
        }
    }
}
