package com.example.pricing.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record Quote(UUID quoteId, String requestId, String customerId, BigDecimal subtotal,
                    BigDecimal discount, BigDecimal fees, BigDecimal tax, BigDecimal total,
                    BigDecimal weightKg, Instant createdAt) {
}
