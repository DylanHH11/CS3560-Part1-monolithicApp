package com.example.pricing.domain.catalog;

import java.math.BigDecimal;
import java.util.Map;

public interface CatalogItem {
    String getSku();
    String getName();
    BigDecimal getPrice();
    BigDecimal getWeight();
    Map<String, Long> leafRequirements();
}
