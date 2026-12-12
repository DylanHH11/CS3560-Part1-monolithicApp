package com.example.pricing.infrastructure.config;

import com.example.pricing.domain.catalog.Product;
import com.example.pricing.domain.catalog.ProductBundle;
import com.example.pricing.domain.catalog.ProductCatalog;

import java.math.BigDecimal;
import java.util.List;

final class SeededCatalog {
    private SeededCatalog() {
    }

    static ProductCatalog create() {
        Product keyboard = new Product("SKU-100", "Keyboard", new BigDecimal("60.00"), new BigDecimal("0.8"), 20);
        Product mouse = new Product("SKU-200", "Mouse", new BigDecimal("30.00"), new BigDecimal("0.2"), 20);
        Product cable = new Product("SKU-300", "Cable", new BigDecimal("15.00"), new BigDecimal("0.1"), 30);
        ProductBundle bundle = new ProductBundle("BUNDLE-100", "Keyboard + two mice", List.of(keyboard, mouse, mouse));
        ProductBundle nested = new ProductBundle("BUNDLE-200", "BUNDLE-100 + cable", List.of(bundle, cable));
        return new ProductCatalog(List.of(keyboard, mouse, cable, bundle, nested));
    }
}
