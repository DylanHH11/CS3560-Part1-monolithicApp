package com.example.pricing.domain.pricing;

import java.math.BigDecimal;

public interface CostComponent {
    BigDecimal getCost();
    String getDescription();
}
