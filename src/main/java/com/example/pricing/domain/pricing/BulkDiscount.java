package com.example.pricing.domain.pricing;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class BulkDiscount implements DiscountStrategy {
    private final PricingSettings settings;

    public BulkDiscount(PricingSettings settings) {
        this.settings = settings;
    }

    @Override
    public BigDecimal calculateDiscount(BigDecimal subtotal) {
        if (!settings.qualifiesForBulk(subtotal)) {
            return new BigDecimal("0.00");
        }
        return subtotal.multiply(settings.bulkDiscountRate()).setScale(2, RoundingMode.HALF_UP);
    }
}
