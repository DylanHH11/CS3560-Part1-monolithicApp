package com.example.pricing.domain.validation;

import com.example.pricing.domain.catalog.CatalogItem;
import com.example.pricing.domain.catalog.ProductCatalog;
import com.example.pricing.domain.exception.OutOfStockException;
import com.example.pricing.domain.model.CartContext;
import com.example.pricing.domain.model.CartLine;

import java.math.BigDecimal;
import java.util.Map;
import java.util.TreeMap;

public final class StockValidationHandler extends ValidationHandler {
    private final ProductCatalog catalog;

    public StockValidationHandler(ProductCatalog catalog, ValidationHandler next) {
        super(next);
        this.catalog = catalog;
    }

    @Override
    protected CartContext handle(CartContext context) {
        BigDecimal subtotal = new BigDecimal("0.00");
        BigDecimal weight = BigDecimal.ZERO;
        Map<String, Long> demand = new TreeMap<>();

        for (CartLine line : context.request().items()) {
            CatalogItem item = catalog.find(line.itemId());
            BigDecimal quantity = BigDecimal.valueOf(line.quantity());
            subtotal = subtotal.add(item.getPrice().multiply(quantity));
            weight = weight.add(item.getWeight().multiply(quantity));
            item.leafRequirements().forEach((sku, units) ->
                    demand.merge(sku, Math.multiplyExact(units, line.quantity()), Math::addExact));
        }

        validateAvailableStock(demand);
        return new CartContext(context.request(), subtotal, weight, demand);
    }

    private void validateAvailableStock(Map<String, Long> demand) {
        for (Map.Entry<String, Long> entry : demand.entrySet()) {
            if (entry.getValue() > catalog.stockOf(entry.getKey())) {
                throw new OutOfStockException(entry.getKey());
            }
        }
    }
}
