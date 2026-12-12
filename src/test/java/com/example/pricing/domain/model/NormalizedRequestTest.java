package com.example.pricing.domain.model;

import com.example.pricing.domain.exception.InvalidRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NormalizedRequestTest {
    @Test
    void canonicalizesAndSnapshotsLinesWithoutChangingExactItemIds() {
        List<CartLine> lines = new ArrayList<>(List.of(
                new CartLine("SKU-300", 1), new CartLine(" SKU-100", 100), new CartLine(" SKU-100", 1)));
        QuoteCommand command = new QuoteCommand(" id ", " alice ", lines, " BULK10 ", true, false);
        lines.clear();
        NormalizedRequest normalized = NormalizedRequest.from(command);

        assertThat(normalized).isEqualTo(new NormalizedRequest("id", "alice",
                List.of(new CartLine(" SKU-100", 101), new CartLine("SKU-300", 1)), "BULK10", true, false));
        assertThatThrownBy(() -> normalized.items().clear()).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> command.items().clear()).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void blankPromoIsOmittedAndEveryNormalizedFieldContributesToIdentity() {
        List<CartLine> lines = List.of(new CartLine("SKU-200", 1));
        NormalizedRequest original = NormalizedRequest.from(new QuoteCommand("id", "alice", lines, null, false, false));
        assertThat(NormalizedRequest.from(new QuoteCommand("id", " alice ", lines, " ", false, false)))
                .isEqualTo(original);
        assertThat(NormalizedRequest.from(new QuoteCommand("id", "bob", lines, null, false, false)))
                .isNotEqualTo(original);
        assertThat(NormalizedRequest.from(new QuoteCommand("id", "alice", lines, "BULK10", false, false)))
                .isNotEqualTo(original);
        assertThat(NormalizedRequest.from(new QuoteCommand("id", "alice", lines, null, true, false)))
                .isNotEqualTo(original);
        assertThat(NormalizedRequest.from(new QuoteCommand("id", "alice", lines, null, false, true)))
                .isNotEqualTo(original);
        assertThat(NormalizedRequest.from(new QuoteCommand("id", "alice",
                List.of(new CartLine("SKU-200", 2)), null, false, false))).isNotEqualTo(original);
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1, 101})
    void rejectsOutOfRangeSubmittedLineEvenBeforeMerging(long quantity) {
        assertInvalid("id", "alice", List.of(new CartLine("SKU-200", quantity), new CartLine("SKU-200", 1)));
    }

    @Test
    void rejectsMissingOrBlankStructuralValues() {
        List<CartLine> valid = List.of(new CartLine("SKU-200", 1));
        assertInvalid(null, "alice", valid);
        assertInvalid("id", " ", valid);
        assertInvalid("id", "alice", null);
        assertInvalid("id", "alice", List.of());
        assertInvalid("id", "alice", Collections.singletonList(null));
        assertInvalid("id", "alice", List.of(new CartLine(" ", 1)));
    }

    private void assertInvalid(String id, String customer, List<CartLine> lines) {
        assertThatThrownBy(() -> NormalizedRequest.from(new QuoteCommand(id, customer, lines, null, false, false)))
                .isInstanceOf(InvalidRequestException.class);
    }
}
