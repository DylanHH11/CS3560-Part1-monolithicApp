package com.example.pricing.domain.pricing;

import java.math.BigDecimal;

public record BaseCartCost(BigDecimal cost) implements CostComponent {
    @Override
    public BigDecimal getCost() {
        return cost;
    }

    @Override
    public String getDescription() {
        return "Discounted merchandise";
    }
}
