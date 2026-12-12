package com.example.pricing.domain.pricing;

import java.math.BigDecimal;

public interface TaxStrategy {
    BigDecimal calculateTax(BigDecimal taxableAmount);
}
