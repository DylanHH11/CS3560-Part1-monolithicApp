package com.example.pricing.infrastructure.event;

import com.example.pricing.domain.event.QuoteGeneratedEvent;
import com.example.pricing.domain.port.QuoteEventPublisher;
import org.springframework.context.ApplicationEventPublisher;

public final class SpringQuoteEventPublisher implements QuoteEventPublisher {
    private final ApplicationEventPublisher publisher;

    public SpringQuoteEventPublisher(ApplicationEventPublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public void publish(QuoteGeneratedEvent event) {
        publisher.publishEvent(event);
    }
}
