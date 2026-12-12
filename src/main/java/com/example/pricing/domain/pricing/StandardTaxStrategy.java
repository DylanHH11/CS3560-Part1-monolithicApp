package com.example.pricing.domain.pricing;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class StandardTaxStrategy implements TaxStrategy {
    private final PricingSettings settings;

    public StandardTaxStrategy(PricingSettings settings) {
        this.settings = settings;
    }

    @Override
    public BigDecimal calculateTax(BigDecimal taxableAmount) {
        return taxableAmount.multiply(settings.taxRate()).setScale(2, RoundingMode.HALF_UP);
    }
}
