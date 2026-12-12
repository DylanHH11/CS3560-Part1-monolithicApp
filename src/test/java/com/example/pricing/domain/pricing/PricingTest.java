package com.example.pricing.domain.pricing;

import com.example.pricing.domain.model.CartContext;
import com.example.pricing.domain.model.CartLine;
import com.example.pricing.domain.model.NormalizedRequest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PricingTest {
    private final PricingSettings settings = new PricingSettings(
            decimal("0.0825"), decimal("100.00"), decimal("0.10"), decimal("4.99"), decimal("14.99"));

    @Test
    void discountStrategiesRespectThresholdAndRoundHalfUp() {
        BulkDiscount bulk = new BulkDiscount(settings);
        PromoDiscount promo = new PromoDiscount(settings);
        assertThat(bulk.calculateDiscount(decimal("99.99"))).isEqualTo(decimal("0.00"));
        assertThat(bulk.calculateDiscount(decimal("100.00"))).isEqualTo(decimal("10.00"));
        assertThat(bulk.calculateDiscount(decimal("100.05"))).isEqualTo(decimal("10.01"));
        assertThat(promo.calculateDiscount(decimal("99.99"))).isEqualTo(decimal("0.00"));
        assertThat(promo.calculateDiscount(decimal("100.05"))).isEqualTo(decimal("10.01"));
        assertThat(new NoDiscount().calculateDiscount(decimal("100.05"))).isEqualTo(decimal("0.00"));
    }

    @Test
    void taxUsesConfiguredRateAndRoundsHalfUp() {
        assertThat(new StandardTaxStrategy(settings).calculateTax(decimal("30.00"))).isEqualTo(decimal("2.48"));
        PricingSettings otherSettings = new PricingSettings(decimal("0.20"), decimal("100"), decimal("0.15"),
                decimal("0"), decimal("0"));
        assertThat(new StandardTaxStrategy(otherSettings).calculateTax(decimal("30.00"))).isEqualTo(decimal("6.00"));
        assertThat(new PromoDiscountCreator(otherSettings).createStrategy().calculateDiscount(decimal("100.00")))
                .isEqualTo(decimal("15.00"));
    }

    @Test
    void selectorUsesEachCreatorAndStrategiesUseSettings() {
        PricingStrategySelector selector = new PricingStrategySelector(settings, new NoDiscountCreator(),
                new BulkDiscountCreator(settings), new PromoDiscountCreator(settings));

        assertThat(selector.select(context("99.99", null))).isInstanceOf(NoDiscount.class);
        assertThat(selector.select(context("100.00", null))).isInstanceOf(BulkDiscount.class);
        assertThat(selector.select(context("100.00", "BULK10"))).isInstanceOf(PromoDiscount.class);
        assertThat(new BulkDiscountCreator(settings).createStrategy().calculateDiscount(decimal("150")))
                .isEqualTo(decimal("15.00"));
    }

    @Test
    void decoratorsDelegateAndCombineFeesAndDescriptions() {
        CostComponent base = new BaseCartCost(decimal("108.00"));
        CostComponent gift = new GiftWrapDecorator(base, settings.giftWrapFee());
        CostComponent express = new ExpressShippingDecorator(base, settings.expressShippingFee());
        CostComponent both = new ExpressShippingDecorator(gift, settings.expressShippingFee());

        assertThat(base.getCost()).isEqualTo(decimal("108.00"));
        assertThat(gift.getCost()).isEqualTo(decimal("112.99"));
        assertThat(express.getCost()).isEqualTo(decimal("122.99"));
        assertThat(both.getCost()).isEqualTo(decimal("127.98"));
        assertThat(both.getDescription()).isEqualTo("Discounted merchandise + Gift wrap + Express shipping");
    }

    @Test
    void rejectsMissingOrInvalidSettings() {
        assertThatThrownBy(() -> new PricingSettings(null, decimal("100"), decimal("1"), decimal("0"), decimal("0")))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("tax-rate");
        assertThatThrownBy(() -> new PricingSettings(decimal("0"), decimal("100"), decimal("1.01"),
                decimal("0"), decimal("0"))).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("bulk-discount-rate");
        assertThatThrownBy(() -> new PricingSettings(decimal("0"), decimal("0"), decimal("1"),
                decimal("0"), decimal("0"))).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("bulk-threshold");
        assertThatThrownBy(() -> new PricingSettings(decimal("0"), decimal("100"), decimal("1"),
                decimal("-1"), decimal("0"))).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("gift-wrap-fee");
        assertThatThrownBy(() -> new PricingSettings(decimal("0"), decimal("100"), decimal("1"),
                decimal("0"), decimal("0.001"))).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("express-shipping-fee");
    }

    private CartContext context(String subtotal, String promo) {
        NormalizedRequest request = new NormalizedRequest("id", "alice", List.of(new CartLine("SKU", 1)),
                promo, false, false);
        return new CartContext(request, decimal(subtotal), BigDecimal.ZERO, Map.of());
    }

    private static BigDecimal decimal(String value) {
        return new BigDecimal(value);
    }
}
