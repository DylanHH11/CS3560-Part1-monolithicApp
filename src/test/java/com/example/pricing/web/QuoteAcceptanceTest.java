package com.example.pricing.web;

import com.example.pricing.domain.event.QuoteGeneratedEvent;
import com.example.pricing.domain.port.QuoteStore;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.context.event.EventListener;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class QuoteAcceptanceTest {
    private static final String QUOTE_PATH = "/api/carts/quotes";
    private static final String HISTORY_PATH = "/api/quotes";
    private static final Instant START = Instant.parse("2026-12-11T20:00:00Z");
    private static final String MOUSE = """
            {"requestId":"r1","customerId":"alice","items":[{"itemId":"SKU-200","quantity":1}]}
            """;
    private static final Set<String> QUOTE_FIELDS = Set.of("quoteId", "requestId", "customerId",
            "subtotal", "discount", "fees", "tax", "total", "weightKg", "createdAt");

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private QuoteStore store;
    @Autowired private EventRecorder events;
    @Autowired private TestClock clock;
    @Autowired private RequestMappingHandlerMapping requestMappingHandlerMapping;

    @Test
    void ac1_bundleWithGiftWrap() throws Exception {
        QuoteResponse quote = assertQuote(send(cart("r1", "alice", "BUNDLE-100", 1, ",\"giftWrap\":true"), 200),
                "120.00", "12.00", "4.99", "9.32", "122.31", "1.2");
        assertThat(quote.customerId()).isEqualTo("alice");
        assertThat(quote.requestId()).isEqualTo("r1");
        assertThat(quote.createdAt()).isEqualTo(START);
        assertOnlyQuoteAndEvent(quote);
    }

    @Test
    void ac2_mouseWithoutExtras() throws Exception {
        QuoteResponse quote = assertQuote(send(MOUSE, 200), "30.00", "0.00", "0.00", "2.48", "32.48", "0.2");
        assertOnlyQuoteAndEvent(quote);
    }

    @ParameterizedTest
    @ValueSource(strings = {"SKU-999", "sku-200", " SKU-200"})
    void ac3_unknownSkuNoSideEffects(String itemId) throws Exception {
        expectError(send(cart("r1", "alice", itemId, 1, ""), 404), "ITEM_NOT_FOUND");
        assertNoSideEffects("r1");
    }

    @Test
    void ac4_invalidPromoNoSideEffects() throws Exception {
        expectError(send(cart("r1", "alice", "SKU-200", 1, ",\"promoCode\":\"SAVE99\""), 400), "INVALID_PROMO");
        assertNoSideEffects("r1");
    }

    @Test
    void ac5_identicalReplayOneQuoteOneEvent() throws Exception {
        String originalBody = """
                {"requestId":"r1","customerId":"alice","items":[
                  {"itemId":"SKU-100","quantity":1},{"itemId":"SKU-200","quantity":2}]}
                """;
        String equivalentBody = """
                {"expressShipping":false,"promoCode":"  ","customerId":" alice ","requestId":" r1 ",
                 "items":[{"itemId":"SKU-200","quantity":1},{"itemId":"SKU-100","quantity":1},
                          {"itemId":"SKU-200","quantity":1}],"giftWrap":false}
                """;
        MvcResult original = send(originalBody, 200);
        clock.advance();
        assertThat(body(send(originalBody, 200))).isEqualTo(body(original));
        assertThat(body(send(equivalentBody, 200))).isEqualTo(body(original));
        assertOnlyQuoteAndEvent(quote(original));
    }

    @Test
    void ac6_customerHistoryNewestFirst() throws Exception {
        QuoteResponse first = quote(send(MOUSE, 200));
        QuoteResponse tie = quote(send(cart("r2", "alice", "SKU-100", 1, ""), 200));
        clock.advance();
        QuoteResponse latest = quote(send(cart("r3", "alice", "SKU-300", 1, ""), 200));
        QuoteResponse bob = quote(send(cart("r4", "bob", "BUNDLE-100", 1, ""), 200));

        List<UUID> ties = List.of(first.quoteId(), tie.quoteId()).stream()
                .sorted(Comparator.comparing(UUID::toString)).toList();
        assertThat(history(" alice ")).extracting(QuoteResponse::quoteId)
                .containsExactly(latest.quoteId(), ties.get(0), ties.get(1));
        assertThat(first.createdAt()).isEqualTo(tie.createdAt()).isBefore(latest.createdAt());
        assertThat(history("bob")).containsExactly(bob);
        assertThat(events.quotes).hasSize(4);
    }

    @ParameterizedTest
    @CsvSource({
            "'[]', INVALID_REQUEST",
            "'[{\"itemId\":\"SKU-200\",\"quantity\":0}]', INVALID_REQUEST",
            "'[{\"itemId\":\"SKU-200\",\"quantity\":-1}]', INVALID_REQUEST",
            "'[{\"itemId\":\"SKU-200\",\"quantity\":101}]', INVALID_REQUEST",
            "'[{\"itemId\":\"SKU-200\",\"quantity\":1.5}]', INVALID_REQUEST",
            "'[{\"itemId\":\"SKU-200\",\"quantity\":1.0}]', INVALID_REQUEST",
            "'[{\"itemId\":\"BUNDLE-100\",\"quantity\":10},{\"itemId\":\"SKU-200\",\"quantity\":1}]', OUT_OF_STOCK"
    })
    void ac7_invalidCartAndStock(String items, String code) throws Exception {
        expectError(send("{\"requestId\":\"r1\",\"customerId\":\"alice\",\"items\":" + items + "}", 400), code);
        assertNoSideEffects("r1");
    }

    @Test
    void ac8_conflictingReplayPreservesOriginal() throws Exception {
        MvcResult original = send(MOUSE, 200);
        // A changed payload with all three domain errors still conflicts before domain validation.
        String changed = """
                {"requestId":"r1","customerId":"bob","promoCode":"SAVE99",
                 "items":[{"itemId":"BUNDLE-100","quantity":11},{"itemId":"SKU-999","quantity":1}]}
                """;
        expectError(send(changed, 409), "REQUEST_ID_CONFLICT");
        expectError(send(cart("r1", "bob", "SKU-200", 0, ""), 400), "INVALID_REQUEST");
        assertThat(body(send(MOUSE, 200))).isEqualTo(body(original));
        assertThat(history("bob")).isEmpty();
        assertOnlyQuoteAndEvent(quote(original));
    }

    @Test
    void nestedBundleBothServicesAndEligiblePromoHaveExactValues() throws Exception {
        QuoteResponse quote = assertQuote(send(cart("r1", "alice", "BUNDLE-200", 1,
                        ",\"promoCode\":\" BULK10 \",\"giftWrap\":true,\"expressShipping\":true"), 200),
                "135.00", "13.50", "19.98", "11.67", "153.15", "1.3");
        assertOnlyQuoteAndEvent(quote);
    }

    @Test
    void belowThresholdBulkPromoIsIneligibleAndNullPromoIsOmitted() throws Exception {
        expectError(send(cart("r1", "alice", "SKU-200", 1, ",\"promoCode\":\"BULK10\""), 400), "INVALID_PROMO");
        assertNoSideEffects("r1");
        MvcResult nullPromo = send(cart("r1", "alice", "SKU-200", 1, ",\"promoCode\":null"), 200);
        assertThat(body(send(MOUSE, 200))).isEqualTo(body(nullPromo));
        assertOnlyQuoteAndEvent(quote(nullPromo));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"customerId\":\"alice\",\"items\":[{\"itemId\":\"SKU-200\",\"quantity\":1}]}",
            "{\"requestId\":\"r1\",\"items\":[{\"itemId\":\"SKU-200\",\"quantity\":1}]}",
            "{\"requestId\":\"r1\",\"customerId\":\" \",\"items\":[]}",
            "{\"requestId\":1,\"customerId\":\"alice\",\"items\":[{\"itemId\":\"SKU-200\",\"quantity\":1}]}",
            "{\"requestId\":\"r1\",\"customerId\":\"alice\"}",
            "{\"requestId\":\"r1\",\"customerId\":\"alice\",\"items\":{}}",
            "{\"requestId\":\"r1\",\"customerId\":\"alice\",\"items\":null}",
            "{\"requestId\":\"r1\",\"customerId\":\"alice\",\"items\":[null]}",
            "{\"requestId\":\"r1\",\"customerId\":\"alice\",\"items\":[{\"quantity\":1}]}",
            "{\"requestId\":\"r1\",\"customerId\":\"alice\",\"items\":[{\"itemId\":\"SKU-200\"}]}",
            "{\"requestId\":\"r1\",\"customerId\":\"alice\",\"items\":[{\"itemId\":\"SKU-200\",\"quantity\":\"1\"}]}",
            "{\"requestId\":\"r1\",\"customerId\":\"alice\",\"items\":[{\"itemId\":\"SKU-200\",\"quantity\":true}]}",
            "{\"requestId\":\"r1\",\"customerId\":\"alice\",\"items\":[{\"itemId\":\"SKU-200\",\"quantity\":null}]}",
            "{\"requestId\":\"r1\",\"customerId\":\"alice\",\"items\":[{\"itemId\":\"SKU-200\",\"quantity\":2147483648}]}",
            "{\"requestId\":\"r1\",\"customerId\":\"alice\",\"items\":[{\"itemId\":false,\"quantity\":1}]}",
            "{\"requestId\":\"r1\",\"customerId\":\"alice\",\"items\":[{\"itemId\":\"SKU-200\",\"quantity\":1,\"extra\":0}]}",
            "{\"requestId\":\"r1\",\"customerId\":\"alice\",\"items\":[{\"itemId\":\"SKU-200\",\"quantity\":1}],\"extra\":0}",
            "{\"requestId\":\"r1\",\"customerId\":\"alice\",\"items\":[{\"itemId\":\"SKU-200\",\"quantity\":1}],\"promoCode\":123}",
            "{\"requestId\":\"r1\",\"customerId\":\"alice\",\"items\":[{\"itemId\":\"SKU-200\",\"quantity\":1}],\"giftWrap\":\"true\"}",
            "{\"requestId\":\"r1\",\"customerId\":\"alice\",\"items\":[{\"itemId\":\"SKU-200\",\"quantity\":1}],\"giftWrap\":null}",
            "{\"requestId\":\"r1\",\"customerId\":\"alice\",\"items\":[{\"itemId\":\"SKU-200\",\"quantity\":1}],\"expressShipping\":0}",
            "{\"requestId\":\"r1\",\"customerId\":\"alice\",\"items\":[{\"itemId\":\"SKU-200\",\"quantity\":1}],\"expressShipping\":null}",
            "{\"requestId\":\"r1\",\"customerId\":\"alice\",\"items\":[{\"itemId\":\"SKU-200\",\"quantity\":1}]} {}",
            "{\"requestId\":\"r1\",", "null", "[]", ""
    })
    void malformedAndStrictlyTypedRequestsFailBeforeStorage(String request) throws Exception {
        expectError(send(request, 400), "INVALID_REQUEST");
        assertNoSideEffects("r1");
    }

    @Test
    void historyRequiresNonblankFilterAndReturnsEmptyArrayForUnknownCustomer() throws Exception {
        expectError(mvc.perform(get(HISTORY_PATH)).andExpect(status().isBadRequest()).andReturn(), "INVALID_REQUEST");
        expectError(mvc.perform(get(HISTORY_PATH).param("customerId", "  "))
                .andExpect(status().isBadRequest()).andReturn(), "INVALID_REQUEST");
        assertThat(history("nobody")).isEmpty();
        assertThat(events.quotes).isEmpty();
    }

    @Test
    void unexpectedExceptionUsesSafeGenericResponseAndLeavesNoSideEffects() throws Exception {
        clock.failNextCall();
        MvcResult failure = send(MOUSE, 500);
        expectError(failure, "INTERNAL_ERROR");
        assertThat(body(failure)).doesNotContain("test-only clock failure", "IllegalStateException");
        assertNoSideEffects("r1");
        assertOnlyQuoteAndEvent(quote(send(MOUSE, 200)));
    }

    @Test
    void staticAssetsAndExactlyTwoBusinessMappings() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk()).andExpect(forwardedUrl("index.html"));
        mvc.perform(get("/index.html")).andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Cart Pricing Engine")));
        mvc.perform(get("/style.css")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(".catalog")));
        String script = body(mvc.perform(get("/app.js")).andExpect(status().isOk()).andReturn());
        assertThat(script).contains("fetch(", "/api/carts/quotes", "/api/quotes?");
        Set<String> paths = requestMappingHandlerMapping.getHandlerMethods().entrySet().stream()
                .filter(entry -> entry.getValue().getBeanType().getPackageName().equals("com.example.pricing.web"))
                .flatMap(entry -> entry.getKey().getMethodsCondition().getMethods().stream()
                        .flatMap(method -> entry.getKey().getPatternValues().stream().map(path -> method + " " + path)))
                .collect(Collectors.toSet());
        assertThat(paths).containsExactlyInAnyOrder("POST " + QUOTE_PATH, "GET " + HISTORY_PATH);
        assertThat(events.quotes).isEmpty();
    }

    @Test
    void concurrentIdenticalPostsShareOneStoredQuoteAndAuditEvent() throws Exception {
        List<MvcResult> results = parallelPosts(List.of(MOUSE, MOUSE, MOUSE, MOUSE, MOUSE, MOUSE));
        MvcResult winner = results.get(0);
        for (MvcResult result : results) {
            assertThat(result.getResponse().getStatus()).isEqualTo(200);
            assertThat(body(result)).isEqualTo(body(winner));
        }
        assertOnlyQuoteAndEvent(quote(winner));
    }

    @Test
    void concurrentConflictingPostsHaveExactlyOneWinner() throws Exception {
        List<MvcResult> results = parallelPosts(List.of(MOUSE, cart("r1", "bob", "SKU-100", 1, "")));
        assertThat(results).extracting(result -> result.getResponse().getStatus())
                .containsExactlyInAnyOrder(200, 409);
        MvcResult winner = results.stream().filter(result -> result.getResponse().getStatus() == 200).findFirst().orElseThrow();
        MvcResult loser = results.stream().filter(result -> result.getResponse().getStatus() == 409).findFirst().orElseThrow();
        expectError(loser, "REQUEST_ID_CONFLICT");
        QuoteResponse stored = quote(winner);
        assertOnlyQuoteAndEvent(stored);
        assertThat(history(stored.customerId().equals("alice") ? "bob" : "alice")).isEmpty();
    }

    private List<MvcResult> parallelPosts(List<String> requests) throws Exception {
        clock.synchronizeNextCalls(requests.size());
        ExecutorService pool = Executors.newFixedThreadPool(requests.size());
        try {
            List<Future<MvcResult>> pending = new ArrayList<>();
            for (String request : requests) {
                pending.add(pool.submit(() -> mvc.perform(post(QUOTE_PATH).contentType(MediaType.APPLICATION_JSON)
                        .content(request)).andReturn()));
            }
            List<MvcResult> results = new ArrayList<>();
            for (Future<MvcResult> future : pending) {
                results.add(future.get(10, TimeUnit.SECONDS));
            }
            return results;
        } finally {
            pool.shutdownNow();
            clock.stopSynchronizing();
        }
    }

    private QuoteResponse assertQuote(MvcResult result, String subtotal, String discount, String fees,
                                      String tax, String total, String weight) throws Exception {
        JsonNode fields = json.readTree(body(result));
        assertThat(fields.properties()).extracting(java.util.Map.Entry::getKey)
                .containsExactlyInAnyOrderElementsOf(QUOTE_FIELDS);
        for (String field : List.of("subtotal", "discount", "fees", "tax", "total", "weightKg")) {
            assertThat(fields.get(field).isNumber()).as(field).isTrue();
        }
        QuoteResponse quote = quote(result);
        assertThat(quote.subtotal()).isEqualTo(new BigDecimal(subtotal));
        assertThat(quote.discount()).isEqualTo(new BigDecimal(discount));
        assertThat(quote.fees()).isEqualTo(new BigDecimal(fees));
        assertThat(quote.tax()).isEqualTo(new BigDecimal(tax));
        assertThat(quote.total()).isEqualTo(new BigDecimal(total));
        assertThat(quote.weightKg()).isEqualByComparingTo(weight);
        assertThat(quote.quoteId()).isNotNull();
        return quote;
    }

    private void assertOnlyQuoteAndEvent(QuoteResponse quote) throws Exception {
        assertThat(history(quote.customerId())).containsExactly(quote);
        assertThat(store.findByRequestId(quote.requestId())).isPresent();
        assertThat(events.quotes).extracting(event -> QuoteResponse.from(event.quote())).containsExactly(quote);
    }

    private void assertNoSideEffects(String requestId) throws Exception {
        assertThat(store.findByRequestId(requestId)).isEmpty();
        assertThat(history("alice")).isEmpty();
        assertThat(events.quotes).isEmpty();
    }

    private void expectError(MvcResult result, String code) throws Exception {
        JsonNode error = json.readTree(body(result));
        assertThat(error.properties()).extracting(java.util.Map.Entry::getKey).containsExactlyInAnyOrder("code", "message");
        assertThat(error.get("code").textValue()).isEqualTo(code);
        assertThat(error.get("message").textValue()).isNotBlank();
    }

    private MvcResult send(String request, int expectedStatus) throws Exception {
        return mvc.perform(post(QUOTE_PATH).contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().is(expectedStatus))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andReturn();
    }

    private List<QuoteResponse> history(String customerId) throws Exception {
        MvcResult result = mvc.perform(get(HISTORY_PATH).param("customerId", customerId))
                .andExpect(status().isOk()).andReturn();
        return List.of(json.readValue(body(result), QuoteResponse[].class));
    }

    private QuoteResponse quote(MvcResult result) throws Exception {
        return json.readValue(body(result), QuoteResponse.class);
    }

    private static String body(MvcResult result) throws Exception {
        return result.getResponse().getContentAsString();
    }

    private static String cart(String id, String customer, String item, int quantity, String extraFields) {
        return """
                {"requestId":"%s","customerId":"%s","items":[{"itemId":"%s","quantity":%d}]%s}
                """.formatted(id, customer, item, quantity, extraFields);
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Fixtures {
        @Bean
        @Primary
        TestClock testClock() {
            return new TestClock();
        }

        @Bean
        EventRecorder eventRecorder() {
            return new EventRecorder();
        }
    }

    static final class EventRecorder {
        private final ConcurrentLinkedQueue<QuoteGeneratedEvent> quotes = new ConcurrentLinkedQueue<>();

        @EventListener
        void record(QuoteGeneratedEvent event) {
            quotes.add(event);
        }
    }

    static final class TestClock extends Clock {
        private final AtomicReference<Instant> now = new AtomicReference<>(START);
        private final AtomicBoolean fail = new AtomicBoolean();
        private volatile CyclicBarrier barrier;

        void advance() {
            now.updateAndGet(instant -> instant.plusSeconds(1));
        }

        void failNextCall() {
            fail.set(true);
        }

        void synchronizeNextCalls(int callers) {
            barrier = new CyclicBarrier(callers);
        }

        void stopSynchronizing() {
            barrier = null;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return Clock.fixed(now.get(), zone);
        }

        @Override
        public Instant instant() {
            if (fail.getAndSet(false)) {
                throw new IllegalStateException("test-only clock failure");
            }
            CyclicBarrier currentBarrier = barrier;
            if (currentBarrier != null) {
                try {
                    currentBarrier.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                    throw new AssertionError(error);
                } catch (BrokenBarrierException | TimeoutException error) {
                    throw new AssertionError(error);
                }
            }
            return now.get();
        }
    }
}
