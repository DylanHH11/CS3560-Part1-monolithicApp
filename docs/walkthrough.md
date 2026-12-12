# Part 1 presentation walkthrough

Run `mvn clean verify` and `java -jar target/cs3560-part1-monolith-1.0.0.jar --server.address=127.0.0.1`. Open http://localhost:8080. The [README](../README.md) provides Windows setup and API commands.

## Execution flow

`CartController.generateQuote` maps the request to `CheckoutService.generateQuote`. `NormalizedRequest.from` validates IDs and canonicalizes items and promo. The validation chain resolves the entire catalog, computes recursive demand, enforces stock and validates promo. The selector chooses a discount factory and strategy. `price` applies discount, fulfillment decorators, tax and total. Atomic `InMemoryQuoteStore.saveIfAbsent` selects one winner and only that winner publishes the audit event. Identical normalized requests replay the original quote. History filters by customer and sorts newest first.

## Pattern files

See [the complete eight-pattern map](design-patterns.md#implementation-locations). Open `domain/catalog/ProductBundle.java` for Composite, `application/CheckoutService.java` for Facade and Decorator, `domain/pricing/PricingStrategySelector.java` and `DiscountCreator.java` for Factory Method, `DiscountStrategy.java` and `TaxStrategy.java` for Strategy, `domain/validation/ValidationHandler.java` for Chain of Responsibility, `infrastructure/persistence/InMemoryQuoteStore.java` for Adapter, and `infrastructure/event/SpringQuoteEventPublisher.java` and `QuoteAuditListener.java` for Observer.

## Acceptance and refactoring

[Acceptance evidence](evidence.md) maps AC-1–8 to `QuoteAcceptanceTest`. The current regression passed 83 tests with zero failures, errors or skips. [Refactoring details](refactoring.md) show actual before and after excerpts for fulfillment composition, request normalization and stock enforcement. Baseline `0897fb1e7ff3d63396f94826adb45413dd3ef2d6`, Stage 05 `cd383d962cb257be7a104a3f83b883b707d42e70`.

## Recording outline — 7 minutes 45 seconds

- 0:00–0:45 — Open `docs/diagrams/architecture.png` and explain the cart and two endpoints.
- 0:45–2:15 — Open the dashboard. Generate BUNDLE-100 with gift wrap, show $122.31, replay, change quantity for 409, and load history.
- 2:15–3:35 — Open `NormalizedRequest.java` and `StockValidationHandler.java`. Explain canonical identity and aggregate demand.
- 3:35–5:10 — Open `CheckoutService.java`, `ProductBundle.java`, and `PricingStrategySelector.java`. Trace the pricing patterns.
- 5:10–6:15 — Open `InMemoryQuoteStore.java` and `QuoteAuditListener.java`. Explain atomic winner and audit.
- 6:15–7:45 — Open `docs/evidence.md`, `docs/refactoring.md`, and `QuoteAcceptanceTest.java`. Show results and the baseline diff.

## Submission checklist

- [x] Source, requirements, use cases, acceptance tests, OpenAPI and four rendered UML diagrams.
- [x] Baseline tag and separate refactor commit.
- [x] Test evidence and actual before/after record.
- [ ] Student records the video and reviews final publication.
