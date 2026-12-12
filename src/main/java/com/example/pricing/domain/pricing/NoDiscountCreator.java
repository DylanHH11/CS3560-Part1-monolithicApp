package com.example.pricing.domain.pricing;

public final class NoDiscountCreator extends DiscountCreator {
    @Override
    public DiscountStrategy createStrategy() {
        return new NoDiscount();
    }
}
