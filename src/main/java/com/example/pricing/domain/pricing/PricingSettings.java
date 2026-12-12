package com.example.pricing.domain.pricing;

import java.math.BigDecimal;

public record PricingSettings(BigDecimal taxRate, BigDecimal bulkThreshold, BigDecimal bulkDiscountRate,
                              BigDecimal giftWrapFee, BigDecimal expressShippingFee) {
    public PricingSettings {
        requireRate(taxRate, "tax-rate");
        requireRate(bulkDiscountRate, "bulk-discount-rate");
        if (bulkThreshold == null || bulkThreshold.signum() <= 0) {
            throw new IllegalArgumentException("pricing.bulk-threshold must be positive.");
        }
        requireFee(giftWrapFee, "gift-wrap-fee");
        requireFee(expressShippingFee, "express-shipping-fee");
    }

    public boolean qualifiesForBulk(BigDecimal subtotal) {
        return subtotal.compareTo(bulkThreshold) >= 0;
    }

    private static void requireRate(BigDecimal rate, String property) {
        if (rate == null || rate.signum() < 0 || rate.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException("pricing." + property + " must be between 0 and 1.");
        }
    }

    private static void requireFee(BigDecimal fee, String property) {
        if (fee == null || fee.signum() < 0 || fee.scale() > 2) {
            throw new IllegalArgumentException("pricing." + property + " must be nonnegative with at most two decimal places.");
        }
    }
}
