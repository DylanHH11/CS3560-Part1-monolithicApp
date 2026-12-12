package com.example.pricing.infrastructure.config;

import com.example.pricing.domain.exception.InvalidPromoException;
import com.example.pricing.domain.exception.InvalidRequestException;
import com.example.pricing.domain.exception.ItemNotFoundException;
import com.example.pricing.domain.exception.OutOfStockException;
import com.example.pricing.domain.model.CartContext;
import com.example.pricing.domain.model.CartLine;
import com.example.pricing.domain.model.NormalizedRequest;
import com.example.pricing.domain.model.QuoteCommand;
import com.example.pricing.domain.pricing.PricingSettings;
import com.example.pricing.domain.validation.CartValidationHandler;
import com.example.pricing.domain.validation.PromoValidationHandler;
import com.example.pricing.domain.validation.StockValidationHandler;
import com.example.pricing.domain.validation.ValidationHandler;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ValidationChainTest {
    private final ValidationHandler chain = new CartValidationHandler(new StockValidationHandler(SeededCatalog.create(),
            new PromoValidationHandler(new PricingSettings(new BigDecimal("0.0825"), new BigDecimal("100.00"),
                    new BigDecimal("0.10"), new BigDecimal("4.99"), new BigDecimal("14.99")))));

    @Test
    void aggregatesDemandAcrossNestedBundlesAndDuplicateLines() {
        CartContext checked = chain.validate(context(" BULK10 ", new CartLine("BUNDLE-200", 1),
                new CartLine("BUNDLE-100", 1), new CartLine("SKU-300", 1), new CartLine("SKU-300", 1)));
        assertThat(checked.subtotal()).isEqualTo(new BigDecimal("285.00"));
        assertThat(checked.weightKg()).isEqualByComparingTo("2.7");
        assertThat(checked.demand()).isEqualTo(Map.of("SKU-100", 2L, "SKU-200", 4L, "SKU-300", 3L));
        assertThatThrownBy(() -> checked.demand().clear()).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void enforcesStockBoundaryAndHandlesUnknownItemsBeforeStockOrPromo() {
        assertThat(chain.validate(context(" ", new CartLine("BUNDLE-100", 10))).demand()).containsEntry("SKU-200", 20L);
        assertThatThrownBy(() -> chain.validate(context(null, new CartLine("BUNDLE-100", 11))))
                .isInstanceOf(OutOfStockException.class);
        assertThatThrownBy(() -> chain.validate(context("SAVE99", new CartLine("BUNDLE-100", 10),
                new CartLine("SKU-200", 1)))).isInstanceOf(OutOfStockException.class);
        assertThatThrownBy(() -> chain.validate(context("SAVE99", new CartLine("BUNDLE-100", 11),
                new CartLine("ZZZ", 1)))).isInstanceOf(ItemNotFoundException.class);
    }

    @Test
    void promoMustBeKnownAndEligible() {
        assertThatThrownBy(() -> chain.validate(context("BULK10", new CartLine("SKU-200", 1))))
                .isInstanceOf(InvalidPromoException.class);
        assertThatThrownBy(() -> chain.validate(context("bulk10", new CartLine("BUNDLE-100", 1))))
                .isInstanceOf(InvalidPromoException.class);
    }

    @Test
    void cartHandlerForwardsOnceOnSuccessAndStopsOnFailure() {
        AtomicInteger calls = new AtomicInteger();
        ValidationHandler next = new ValidationHandler(null) {
            @Override
            protected CartContext handle(CartContext context) {
                calls.incrementAndGet();
                return context;
            }
        };
        CartValidationHandler cart = new CartValidationHandler(next);
        CartContext valid = context(null, new CartLine("SKU-200", 1));
        assertThat(cart.validate(valid)).isSameAs(valid);
        CartContext empty = CartContext.forRequest(new NormalizedRequest("id", "alice", List.of(), null, false, false));
        assertThatThrownBy(() -> cart.validate(empty)).isInstanceOf(InvalidRequestException.class);
        assertThat(calls).hasValue(1);
    }

    private CartContext context(String promo, CartLine... lines) {
        return CartContext.forRequest(NormalizedRequest.from(
                new QuoteCommand("id", "alice", List.of(lines), promo, false, false)));
    }
}
