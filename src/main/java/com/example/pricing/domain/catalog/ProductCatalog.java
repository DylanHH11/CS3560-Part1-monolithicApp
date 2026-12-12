package com.example.pricing.domain.catalog;

import com.example.pricing.domain.exception.ItemNotFoundException;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class ProductCatalog {
    private final Map<String, CatalogItem> items;

    public ProductCatalog(List<CatalogItem> items) {
        this.items = items.stream().collect(Collectors.toUnmodifiableMap(CatalogItem::getSku, Function.identity()));
    }

    public CatalogItem find(String sku) {
        CatalogItem item = items.get(sku);
        if (item == null) {
            throw new ItemNotFoundException(sku);
        }
        return item;
    }

    public long stockOf(String sku) {
        return ((Product) find(sku)).stock();
    }
}
