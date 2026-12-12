package com.example.pricing.domain.model;

import java.math.BigDecimal;
import java.util.Map;

public record CartContext(NormalizedRequest request, BigDecimal subtotal, BigDecimal weightKg,
                          Map<String, Long> demand) {
    public CartContext {
        demand = Map.copyOf(demand);
    }

    public static CartContext forRequest(NormalizedRequest request) {
        return new CartContext(request, BigDecimal.ZERO, BigDecimal.ZERO, Map.of());
    }
}
