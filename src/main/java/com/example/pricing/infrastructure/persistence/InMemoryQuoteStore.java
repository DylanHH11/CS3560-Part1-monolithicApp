package com.example.pricing.infrastructure.persistence;

import com.example.pricing.domain.model.Quote;
import com.example.pricing.domain.model.StoredQuote;
import com.example.pricing.domain.port.QuoteStore;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class InMemoryQuoteStore implements QuoteStore {
    private static final Comparator<Quote> HISTORY_ORDER = Comparator.comparing(Quote::createdAt).reversed()
            .thenComparing(quote -> quote.quoteId().toString());

    private final ConcurrentHashMap<String, StoredQuote> quotes = new ConcurrentHashMap<>();

    @Override
    public Optional<StoredQuote> findByRequestId(String requestId) {
        return Optional.ofNullable(quotes.get(requestId));
    }

    @Override
    public Optional<StoredQuote> saveIfAbsent(StoredQuote candidate) {
        return Optional.ofNullable(quotes.putIfAbsent(candidate.request().requestId(), candidate));
    }

    @Override
    public List<Quote> findByCustomerId(String customerId) {
        return quotes.values().stream()
                .map(StoredQuote::quote)
                .filter(quote -> quote.customerId().equals(customerId))
                .sorted(HISTORY_ORDER)
                .toList();
    }
}
