package com.example.pricing.domain.pricing;

public final class PromoDiscountCreator extends DiscountCreator {
    private final PricingSettings settings;

    public PromoDiscountCreator(PricingSettings settings) {
        this.settings = settings;
    }

    @Override
    public DiscountStrategy createStrategy() {
        return new PromoDiscount(settings);
    }
}
