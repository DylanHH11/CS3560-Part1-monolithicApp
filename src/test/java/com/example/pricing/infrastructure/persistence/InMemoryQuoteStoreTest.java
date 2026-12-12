package com.example.pricing.infrastructure.persistence;

import com.example.pricing.domain.model.CartLine;
import com.example.pricing.domain.model.NormalizedRequest;
import com.example.pricing.domain.model.Quote;
import com.example.pricing.domain.model.StoredQuote;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InMemoryQuoteStoreTest {
    private final InMemoryQuoteStore store = new InMemoryQuoteStore();
    private final Instant time = Instant.parse("2026-12-11T20:00:00Z");

    @Test
    void firstInsertionWinsAndIsNeverReplaced() {
        StoredQuote first = entry("id", "alice", "00000000-0000-0000-0000-000000000001", time);
        StoredQuote other = entry("id", "bob", "00000000-0000-0000-0000-000000000002", time);
        assertThat(store.findByRequestId("id")).isEmpty();
        assertThat(store.saveIfAbsent(first)).isEmpty();
        assertThat(store.saveIfAbsent(other)).containsSame(first);
        assertThat(store.findByRequestId("id")).containsSame(first);
        assertThat(store.findByCustomerId("bob")).isEmpty();
    }

    @Test
    void historyUsesUuidStringOrderOnTiesAndSnapshotsResults() {
        StoredQuote late = entry("late", "alice", "00000000-0000-0000-0000-000000000000", time.plusSeconds(1));
        StoredQuote tieFirst = entry("first", "alice", "00000000-0000-0000-0000-000000000001", time);
        StoredQuote tieSecond = entry("second", "alice", "ffffffff-ffff-ffff-ffff-ffffffffffff", time);
        store.saveIfAbsent(tieSecond);
        store.saveIfAbsent(tieFirst);
        List<Quote> snapshot = store.findByCustomerId("alice");
        store.saveIfAbsent(late);
        store.saveIfAbsent(entry("bob", "bob", "00000000-0000-0000-0000-000000000002", time));

        assertThat(snapshot).containsExactly(tieFirst.quote(), tieSecond.quote());
        assertThatThrownBy(snapshot::clear).isInstanceOf(UnsupportedOperationException.class);
        assertThat(store.findByCustomerId("alice")).containsExactly(late.quote(), tieFirst.quote(), tieSecond.quote());
    }

    private StoredQuote entry(String id, String customer, String uuid, Instant when) {
        BigDecimal zero = new BigDecimal("0.00");
        NormalizedRequest request = new NormalizedRequest(id, customer, List.of(new CartLine("SKU-200", 1)),
                null, false, false);
        Quote quote = new Quote(UUID.fromString(uuid), id, customer, zero, zero, zero, zero, zero, zero, when);
        return new StoredQuote(request, quote);
    }
}
