package com.example.pricing.domain.port;

import com.example.pricing.domain.model.Quote;
import com.example.pricing.domain.model.StoredQuote;

import java.util.List;
import java.util.Optional;

public interface QuoteStore {
    Optional<StoredQuote> findByRequestId(String requestId);

    /** Returns the existing winner, or empty when the candidate was inserted. */
    Optional<StoredQuote> saveIfAbsent(StoredQuote candidate);

    List<Quote> findByCustomerId(String customerId);
}
