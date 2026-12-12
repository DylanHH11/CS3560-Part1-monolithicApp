package com.example.pricing.infrastructure.config;

import com.example.pricing.domain.catalog.CatalogItem;
import com.example.pricing.domain.catalog.ProductBundle;
import com.example.pricing.domain.catalog.ProductCatalog;
import com.example.pricing.domain.exception.ItemNotFoundException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SeededCatalogTest {
    private final ProductCatalog catalog = SeededCatalog.create();

    @Test
    void leafCatalogValuesAndExactSkuLookup() {
        assertItem("SKU-100", "60.00", "0.8", Map.of("SKU-100", 1L));
        assertItem("SKU-200", "30.00", "0.2", Map.of("SKU-200", 1L));
        assertItem("SKU-300", "15.00", "0.1", Map.of("SKU-300", 1L));
        assertThat(catalog.stockOf("SKU-100")).isEqualTo(20);
        assertThat(catalog.stockOf("SKU-200")).isEqualTo(20);
        assertThat(catalog.stockOf("SKU-300")).isEqualTo(30);
        assertThatThrownBy(() -> catalog.find("sku-200")).isInstanceOf(ItemNotFoundException.class);
        assertThatThrownBy(() -> catalog.find("SKU-999")).isInstanceOf(ItemNotFoundException.class);
    }

    @Test
    void bundlesRecursivelySumValuesAndCountRepeatedChildren() {
        assertItem("BUNDLE-100", "120.00", "1.2", Map.of("SKU-100", 1L, "SKU-200", 2L));
        assertItem("BUNDLE-200", "135.00", "1.3", Map.of("SKU-100", 1L, "SKU-200", 2L, "SKU-300", 1L));
    }

    @Test
    void bundleAndCatalogSnapshotTheirInputs() {
        CatalogItem mouse = catalog.find("SKU-200");
        List<CatalogItem> source = new ArrayList<>(List.of(mouse));
        ProductBundle bundle = new ProductBundle("TEST", "Sample bundle", source);
        ProductCatalog snapshot = new ProductCatalog(source);
        source.clear();

        assertThatThrownBy(() -> bundle.children().clear()).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> bundle.leafRequirements().clear()).isInstanceOf(UnsupportedOperationException.class);
        assertThat(bundle.getPrice()).isEqualTo(new BigDecimal("30.00"));
        assertThat(snapshot.find("SKU-200")).isSameAs(mouse);
    }

    private void assertItem(String sku, String price, String weight, Map<String, Long> demand) {
        CatalogItem item = catalog.find(sku);
        assertThat(item.getPrice()).isEqualTo(new BigDecimal(price));
        assertThat(item.getWeight()).isEqualByComparingTo(weight);
        assertThat(item.leafRequirements()).isEqualTo(demand);
    }
}
