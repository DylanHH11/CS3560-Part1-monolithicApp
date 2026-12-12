package com.example.pricing.domain.catalog;

import java.math.BigDecimal;
import java.util.Map;

public record Product(String sku, String name, BigDecimal price, BigDecimal weight,
                      long stock) implements CatalogItem {
    @Override
    public String getSku() {
        return sku;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public BigDecimal getPrice() {
        return price;
    }

    @Override
    public BigDecimal getWeight() {
        return weight;
    }

    @Override
    public Map<String, Long> leafRequirements() {
        return Map.of(sku, 1L);
    }
}
