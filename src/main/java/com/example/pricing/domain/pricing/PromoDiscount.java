package com.example.pricing.domain.pricing;

import java.math.BigDecimal;

public final class PromoDiscount implements DiscountStrategy {
    private final BulkDiscount bulkDiscount;

    public PromoDiscount(PricingSettings settings) {
        this.bulkDiscount = new BulkDiscount(settings);
    }

    @Override
    public BigDecimal calculateDiscount(BigDecimal subtotal) {
        // BULK10 uses the bulk calculation once, with the configured rate.
        return bulkDiscount.calculateDiscount(subtotal);
    }
}
