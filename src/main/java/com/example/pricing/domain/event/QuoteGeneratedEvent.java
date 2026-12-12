package com.example.pricing.domain.event;

import com.example.pricing.domain.model.Quote;

public record QuoteGeneratedEvent(Quote quote) {
}
