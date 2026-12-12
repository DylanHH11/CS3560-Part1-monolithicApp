package com.example.pricing.domain.port;

import com.example.pricing.domain.event.QuoteGeneratedEvent;

public interface QuoteEventPublisher {
    void publish(QuoteGeneratedEvent event);
}
