package com.example.pricing.web;

import com.example.pricing.domain.model.Quote;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record QuoteResponse(UUID quoteId, String requestId, String customerId, BigDecimal subtotal,
                            BigDecimal discount, BigDecimal fees, BigDecimal tax, BigDecimal total,
                            BigDecimal weightKg, Instant createdAt) {
    static QuoteResponse from(Quote quote) {
        return new QuoteResponse(quote.quoteId(), quote.requestId(), quote.customerId(), quote.subtotal(),
                quote.discount(), quote.fees(), quote.tax(), quote.total(), quote.weightKg(), quote.createdAt());
    }
}
