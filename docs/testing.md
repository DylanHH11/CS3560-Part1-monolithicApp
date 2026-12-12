# Testing and verification plan

Java 17, JUnit Jupiter, Spring Boot Test, MockMvc. Use `*Test` and `*AcceptanceTest` names both discovered by Surefire (or explicitly configure Failsafe and `verify`). `mvn clean verify` must execute both; report actual class/test counts and failures. Unit tests exercise public production methods or behavior through callers, not reflection or trivial getter-only padding. Use exact BigDecimal assertions (`compareTo` plus scale where required), deterministic time, no sleeps for concurrency. No test may depend on another's order.

## Unit/behavior coverage map
| Target | Required meaningful checks |
|---|---|
| Product, ProductBundle, ProductCatalog | Leaf price/weight/demand; BUNDLE-100 and BUNDLE-200 recursion, immutable children, multiplicity, unknown/case-sensitive IDs; catalog immutable. |
| QuoteCommand, CartLine, NormalizedRequest | Nonblank IDs, required items, bounds 1/100, reject 0/101/null, canonical line merge/sort, optional flag/promo defaults, different customer/promo/flag/quantity identity; defensive copies. |
| CartContext, ValidationHandler | Empty/invalid cart, forwarding exactly once on success and no forwarding on failure; unknown item before stock/promo; aggregated leaf demand across bundle+leaf and duplicate lines; stock boundary 10 bundles pass, 11 fail, 10+mouse fails; promo absent/blank/eligible/ineligible/unknown. |
| NoDiscount, BulkDiscount, PromoDiscount, StandardTaxStrategy | Below/at/above threshold using direct strategy tests (100.00 not attainable from seeded catalog multiples of 15); zero discount; same rate/no stacking; rounding 30×.0825 -> 2.48, fractional discount half-up; configurable rates. |
| BaseCartCost, CostDecorator, GiftWrapDecorator, ExpressShippingDecorator | Base, individual and stacked fees, exact once per cart regardless of quantity; descriptions and actual delegation; no impact on weight. |
| DiscountCreator subclasses, PricingStrategySelector | Each overriding creator produces correct strategy with configuration; correct selection for no discount, auto bulk, eligible promo; no concrete strategy instantiation in facade. |
| PricingSettings, PricingProperties, ApplicationConfig | Reject missing/out-of-range rates, negative fees, zero threshold, non-cent fees; positive valid configuration binds and startup succeeds; startup failure test using ApplicationContextRunner or equivalent. |
| InMemoryQuoteStore | find absent/present, atomic winner/loser, immutable customer snapshot, no mutation on duplicate, deterministic sorting through store/service contract. |
| CheckoutService, Quote, StoredQuote | Exact quote fields/calculation order/weight, injected Clock, immutable snapshot, same-ID replay, conflict including customer/flags/promo, no store/event on failure, one event for insert only, history customer filter and tie-breaker. |
| Concurrent idempotency | Real InMemoryQuoteStore, multiple threads synchronized with barrier/latch, bounded future timeouts, identical requests all return same winning quote, one store and one event; distinct valid payloads same ID -> one winning result, other conflict. Executor cleanup. |
| SpringQuoteEventPublisher, QuoteAuditListener | Adapter forwards event to Spring, listener receives actual event and logs identifiers (capture log or verify behavior); no fabricated duplicate calls. |
| CartController, DTO mapping, GlobalExceptionHandler | Covered by actual-wiring MockMvc tests: shape, HTTP mappings, fields, errors, no stack trace, missing/invalid JSON and query parameters. |

## Acceptance test mapping
Use `@SpringBootTest` + `@AutoConfigureMockMvc` with actual CheckoutService, catalog, strategies, event publisher and in-memory store. No mocked business path. Test-only controllable Clock bean (`@Primary` or equivalent); advance deterministically for AC-6 and test equal timestamps. Isolate each scenario with fresh context (`@DirtiesContext` per method or equivalent genuine reset of store and recorded events); do not expose production reset endpoints. Capture events via `@RecordApplicationEvents` or test listener with isolation. Verify stored counts via store/history; assert error body code/message and no stack traces.

| Implemented test method in `QuoteAcceptanceTest` | Criteria |
|---|---|
| ac1_bundleWithGiftWrap | AC-1 |
| ac2_mouseWithoutExtras | AC-2 |
| ac3_unknownSkuNoSideEffects | AC-3 |
| ac4_invalidPromoNoSideEffects | AC-4 |
| ac5_identicalReplayOneQuoteOneEvent | AC-5 |
| ac6_customerHistoryNewestFirst | AC-6 (also tie-break case) |
| ac7_invalidCartAndStock | AC-7 (parameterized or separate tests: empty, 0, negative, 101, fraction, aggregate stock) |
| ac8_conflictingReplayPreservesOriginal | AC-8 |

Additional wired cases: nested bundle both services, eligible/ineligible BULK10, blank promo, missing customer/request IDs, malformed JSON, invalid types, omitted flags, normalized replay across equivalent line order and multiplicity, missing/blank history filter, empty history, unknown lowercase SKU, static `/` and asset responses. Test concurrent behavior with actual service/store and thread-safe event counter; do not rely on request-local recording of events emitted on other threads. No exact wall-clock ordering assumptions.

## Browser smoke checklist (manual, not a substitute for tests)
Start app locally, open http://localhost:8080, verify five entries and editable IDs. Use clean state or new customer IDs.
- [x] alice + fresh ID, one BUNDLE-100, gift wrap -> status 200, AC-1 breakdown.
- [x] Repeat without edits -> status 200, original quote ID/time; history contains only one.
- [x] Change quantity with same ID -> 409 REQUEST_ID_CONFLICT; history unchanged.
- [x] New ID, valid cart with SAVE99 -> 400 INVALID_PROMO, no new quote.
- [x] New ID, valid mouse cart -> 200 AC-2; retrieve alice history newest first; create bob quote and confirm isolation.
- [x] Confirm actual status and backend error code/message, no client-side business math; network errors do not show fake status.

See the [observed browser results](evidence.md) from December 11, 2026 (Pacific time). Stage 04 used the ChatGPT in-app browser, with Chromium reporting `Chrome/158.0.0.0` in the local access log.

## Gates
Compile/package, `mvn clean verify`, live server curl/PowerShell smoke, browser checks; preserve logs or concise actual outputs in docs/evidence.md, distinguishing executed and pending. Re-run all relevant gates after refactoring; no weakened assertions.
