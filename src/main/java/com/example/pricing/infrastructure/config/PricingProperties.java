package com.example.pricing.infrastructure.config;

import com.example.pricing.domain.pricing.PricingSettings;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

@ConfigurationProperties(prefix = "pricing")
public record PricingProperties(BigDecimal taxRate, BigDecimal bulkThreshold, BigDecimal bulkDiscountRate,
                                BigDecimal giftWrapFee, BigDecimal expressShippingFee) {
    PricingSettings toSettings() {
        return new PricingSettings(taxRate, bulkThreshold, bulkDiscountRate, giftWrapFee, expressShippingFee);
    }
}
