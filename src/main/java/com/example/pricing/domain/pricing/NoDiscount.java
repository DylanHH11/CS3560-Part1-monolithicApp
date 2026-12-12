package com.example.pricing.domain.pricing;

import java.math.BigDecimal;

public final class NoDiscount implements DiscountStrategy {
    @Override
    public BigDecimal calculateDiscount(BigDecimal subtotal) {
        return new BigDecimal("0.00");
    }
}
