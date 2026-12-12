package com.example.pricing.infrastructure.config;

import com.example.pricing.application.CheckoutService;
import com.example.pricing.domain.event.QuoteGeneratedEvent;
import com.example.pricing.domain.exception.DomainException;
import com.example.pricing.domain.exception.InvalidPromoException;
import com.example.pricing.domain.exception.InvalidRequestException;
import com.example.pricing.domain.exception.RequestIdConflictException;
import com.example.pricing.domain.model.CartContext;
import com.example.pricing.domain.model.CartLine;
import com.example.pricing.domain.model.Quote;
import com.example.pricing.domain.model.QuoteCommand;
import com.example.pricing.domain.pricing.PricingSettings;
import com.example.pricing.domain.validation.ValidationHandler;
import com.example.pricing.infrastructure.persistence.InMemoryQuoteStore;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CheckoutServiceTest {
    private static final Instant NOW = Instant.parse("2026-12-11T20:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private final ApplicationConfig config = new ApplicationConfig();
    private final PricingSettings settings = new PricingSettings(new BigDecimal("0.0825"), new BigDecimal("100.00"),
            new BigDecimal("0.10"), new BigDecimal("4.99"), new BigDecimal("14.99"));
    private final InMemoryQuoteStore store = new InMemoryQuoteStore();
    private final Queue<QuoteGeneratedEvent> events = new ConcurrentLinkedQueue<>();
    private final ValidationHandler chain = config.validationChain(config.productCatalog(), settings);

    @Test
    void calculatesNestedCartAndChargesBothFeesOnceRegardlessOfQuantity() {
        CheckoutService checkout = checkout(chain, FIXED_CLOCK);
        Quote quote = checkout.generateQuote(command("alice", List.of(new CartLine("BUNDLE-200", 2)),
                "BULK10", true, true));

        assertThat(quote.quoteId()).isNotNull();
        assertThat(quote.requestId()).isEqualTo("shared");
        assertThat(quote.customerId()).isEqualTo("alice");
        assertThat(quote.createdAt()).isEqualTo(NOW);
        assertThat(quote.subtotal()).isEqualTo(new BigDecimal("270.00"));
        assertThat(quote.discount()).isEqualTo(new BigDecimal("27.00"));
        assertThat(quote.fees()).isEqualTo(new BigDecimal("19.98"));
        assertThat(quote.tax()).isEqualTo(new BigDecimal("21.70"));
        assertThat(quote.total()).isEqualTo(new BigDecimal("284.68"));
        assertThat(quote.weightKg()).isEqualByComparingTo("2.6");
        assertThat(store.findByRequestId("shared").orElseThrow().quote()).isSameAs(quote);
        assertThat(events).containsExactly(new QuoteGeneratedEvent(quote));
    }

    @Test
    void replaysNormalizedRequestAndConflictsOnCustomerPromoOrFlags() {
        CheckoutService checkout = checkout(chain, FIXED_CLOCK);
        List<CartLine> lines = List.of(new CartLine("SKU-200", 2), new CartLine("SKU-100", 1));
        Quote quote = checkout.generateQuote(command("alice", lines, null, false, false));
        assertThat(checkout.generateQuote(command(" alice ", List.of(new CartLine("SKU-200", 1),
                new CartLine("SKU-100", 1), new CartLine("SKU-200", 1)), " ", false, false))).isSameAs(quote);
        assertThatThrownBy(() -> checkout.generateQuote(command("bob", lines, null, false, false)))
                .isInstanceOf(RequestIdConflictException.class);
        assertThatThrownBy(() -> checkout.generateQuote(command("alice", lines, "BULK10", false, false)))
                .isInstanceOf(RequestIdConflictException.class);
        assertThatThrownBy(() -> checkout.generateQuote(command("alice", lines, null, false, true)))
                .isInstanceOf(RequestIdConflictException.class);
        assertThat(checkout.getQuotes(" alice ")).containsExactly(quote);
        assertThat(checkout.getQuotes("bob")).isEmpty();
        assertThat(events).containsExactly(new QuoteGeneratedEvent(quote));
    }

    @Test
    void validationFailureDoesNotStoreOrPublishAndLeavesIdReusable() {
        CheckoutService checkout = checkout(chain, FIXED_CLOCK);
        assertThatThrownBy(() -> checkout.generateQuote(command("alice", mouse(), "SAVE99", false, false)))
                .isInstanceOf(InvalidPromoException.class);
        assertThatThrownBy(() -> checkout.getQuotes(" ")).isInstanceOf(InvalidRequestException.class);
        assertThat(store.findByRequestId("shared")).isEmpty();
        assertThat(events).isEmpty();

        Quote quote = checkout.generateQuote(command("alice", mouse(), null, false, false));
        assertThat(checkout.getQuotes("alice")).containsExactly(quote);
        assertThat(events).containsExactly(new QuoteGeneratedEvent(quote));
    }

    @Test
    void concurrentEquivalentRequestsReachAtomicInsertAndReturnOneQuote() throws Exception {
        int threads = 8;
        CheckoutService checkout = checkout(chain, clockAtInsertBarrier(threads));
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Future<Quote>> results = new ArrayList<>();
            for (int index = 0; index < threads; index++) {
                results.add(pool.submit(() -> checkout.generateQuote(command("alice", mouse(), null, false, false))));
            }
            Quote winner = results.get(0).get(10, TimeUnit.SECONDS);
            for (Future<Quote> result : results) {
                assertThat(result.get(10, TimeUnit.SECONDS)).isSameAs(winner);
            }
            assertThat(checkout.getQuotes("alice")).containsExactly(winner);
            assertThat(events).containsExactly(new QuoteGeneratedEvent(winner));
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void concurrentDifferentCustomersWithSameIdHaveOneWinnerAndOneConflict() throws Exception {
        CheckoutService checkout = checkout(chain, clockAtInsertBarrier(2));
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<Object> alice = pool.submit(() -> quoteOrError(checkout, "alice"));
            Future<Object> bob = pool.submit(() -> quoteOrError(checkout, "bob"));
            List<Object> results = List.of(alice.get(10, TimeUnit.SECONDS), bob.get(10, TimeUnit.SECONDS));
            Quote winner = store.findByRequestId("shared").orElseThrow().quote();

            assertThat(results).containsExactlyInAnyOrder(winner, "REQUEST_ID_CONFLICT");
            assertThat(checkout.getQuotes(winner.customerId())).containsExactly(winner);
            assertThat(events).containsExactly(new QuoteGeneratedEvent(winner));
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void validationFailureRechecksIdCommittedAfterInitialLookup() throws Exception {
        CountDownLatch validating = new CountDownLatch(1);
        CountDownLatch inserted = new CountDownLatch(1);
        ValidationHandler waitForInsert = new ValidationHandler(chain) {
            @Override
            protected CartContext handle(CartContext context) {
                if (context.request().promoCode() != null) {
                    validating.countDown();
                    await(inserted);
                }
                return context;
            }
        };
        CheckoutService checkout = checkout(waitForInsert, FIXED_CLOCK);
        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            Future<String> loser = pool.submit(() -> {
                try {
                    checkout.generateQuote(command("alice", mouse(), "SAVE99", false, false));
                    return "unexpected success";
                } catch (DomainException failure) {
                    return failure.code();
                }
            });
            await(validating);
            Quote winner = checkout.generateQuote(command("alice", mouse(), null, false, false));
            inserted.countDown();

            assertThat(loser.get(10, TimeUnit.SECONDS)).isEqualTo("REQUEST_ID_CONFLICT");
            assertThat(checkout.getQuotes("alice")).containsExactly(winner);
            assertThat(events).containsExactly(new QuoteGeneratedEvent(winner));
        } finally {
            pool.shutdownNow();
        }
    }

    private CheckoutService checkout(ValidationHandler validation, Clock clock) {
        return new CheckoutService(validation, config.pricingStrategies(settings), config.taxStrategy(settings),
                settings, store, events::add, clock);
    }

    private Object quoteOrError(CheckoutService checkout, String customer) {
        try {
            return checkout.generateQuote(command(customer, mouse(), null, false, false));
        } catch (DomainException failure) {
            return failure.code();
        }
    }

    private QuoteCommand command(String customer, List<CartLine> items, String promo, boolean gift, boolean express) {
        return new QuoteCommand("shared", customer, items, promo, gift, express);
    }

    private List<CartLine> mouse() {
        return List.of(new CartLine("SKU-200", 1));
    }

    private static void await(CountDownLatch latch) {
        try {
            assertThat(latch.await(5, TimeUnit.SECONDS)).isTrue();
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new AssertionError(error);
        }
    }

    private static Clock clockAtInsertBarrier(int callers) {
        CyclicBarrier barrier = new CyclicBarrier(callers);
        return new Clock() {
            @Override
            public ZoneId getZone() {
                return ZoneOffset.UTC;
            }

            @Override
            public Clock withZone(ZoneId zone) {
                return FIXED_CLOCK.withZone(zone);
            }

            @Override
            public Instant instant() {
                try {
                    barrier.await(5, TimeUnit.SECONDS);
                    return NOW;
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                    throw new AssertionError(error);
                } catch (java.util.concurrent.BrokenBarrierException | java.util.concurrent.TimeoutException error) {
                    throw new AssertionError(error);
                }
            }
        };
    }
}
