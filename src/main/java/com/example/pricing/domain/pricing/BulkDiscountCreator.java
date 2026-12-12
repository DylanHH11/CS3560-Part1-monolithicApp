package com.example.pricing.domain.pricing;

public final class BulkDiscountCreator extends DiscountCreator {
    private final PricingSettings settings;

    public BulkDiscountCreator(PricingSettings settings) {
        this.settings = settings;
    }

    @Override
    public DiscountStrategy createStrategy() {
        return new BulkDiscount(settings);
    }
}
