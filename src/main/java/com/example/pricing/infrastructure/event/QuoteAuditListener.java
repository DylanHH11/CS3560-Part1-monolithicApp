package com.example.pricing.infrastructure.event;

import com.example.pricing.domain.event.QuoteGeneratedEvent;
import com.example.pricing.domain.model.Quote;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;

public final class QuoteAuditListener {
    private static final Logger LOG = LoggerFactory.getLogger(QuoteAuditListener.class);

    @EventListener
    public void onQuoteGenerated(QuoteGeneratedEvent event) {
        Quote quote = event.quote();
        LOG.info("Quote generated quoteId={} requestId={} customerId={}", quote.quoteId(),
                singleLine(quote.requestId()), singleLine(quote.customerId()));
    }

    private static String singleLine(String value) {
        return value.replace("\r", "\\r").replace("\n", "\\n");
    }
}
