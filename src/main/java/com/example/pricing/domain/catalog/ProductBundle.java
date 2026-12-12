package com.example.pricing.domain.catalog;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public record ProductBundle(String sku, String name,
                            List<CatalogItem> children) implements CatalogItem {
    public ProductBundle {
        children = List.copyOf(children);
        if (children.isEmpty()) {
            throw new IllegalArgumentException("Bundle must contain at least one item.");
        }
    }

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
        return children.stream().map(CatalogItem::getPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    public BigDecimal getWeight() {
        return children.stream().map(CatalogItem::getWeight).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    public Map<String, Long> leafRequirements() {
        Map<String, Long> demand = new HashMap<>();
        for (CatalogItem child : children) {
            child.leafRequirements().forEach((sku, quantity) -> demand.merge(sku, quantity, Math::addExact));
        }
        return Map.copyOf(demand);
    }
}
