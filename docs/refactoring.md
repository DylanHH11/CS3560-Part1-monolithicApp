# Stage 05 refactoring record

Baseline `initial-llm-baseline` resolves to `0897fb1e7ff3d63396f94826adb45413dd3ef2d6`. The student approved these three extractions on December 11, 2026. Only the three Java files below changed in production. The baseline tag preserves the full original method bodies.

## R1 — Fulfillment composition

Source method: [`price`](../src/main/java/com/example/pricing/application/CheckoutService.java).

Before, at `initial-llm-baseline`:

```java
CostComponent cost = new BaseCartCost(discountedCost);
```

After:

```java
BigDecimal taxableAmount = buildFulfillmentCost(discountedCost, request).getCost();
```

Extract Method gives pricing one level of abstraction. The helper retains gift-wrap then express ordering. Targeted regression used `PricingTest, CheckoutServiceTest`.

## R2 — Request normalization

Source method: [`from`](../src/main/java/com/example/pricing/domain/model/NormalizedRequest.java).

Before, at `initial-llm-baseline`:

```java
for (CartLine line : command.items()) {
```

After:

```java
List<CartLine> items = normalizeItems(command.items());
String promo = normalizePromo(command.promoCode());
```

The named helpers separate item aggregation and promo cleanup. ID checks still precede either helper. Targeted regression used `NormalizedRequestTest, CheckoutServiceTest`.

## R3 — Stock enforcement

Source method: [`handle`](../src/main/java/com/example/pricing/domain/validation/StockValidationHandler.java).

Before, at `initial-llm-baseline`:

```java
if (entry.getValue() > catalog.stockOf(entry.getKey())) {
```

After:

```java
validateAvailableStock(demand);
```

The call follows complete recursive demand calculation. The helper still iterates the same sorted map, preserving error precedence. Targeted regression used `ValidationChainTest, SeededCatalogTest`.

See [the test and runtime evidence](evidence.md) for the complete regression. The dedicated refactoring commit precedes Stage 06 documentation in Git. Compare the Java files with `git diff initial-llm-baseline..HEAD -- src/main/java/com/example/pricing/application/CheckoutService.java src/main/java/com/example/pricing/domain/model/NormalizedRequest.java src/main/java/com/example/pricing/domain/validation/StockValidationHandler.java`.


Regression: clean verify passed 83 tests, zero failures, errors, or skips. Tested source files matched the current source by SHA-256.
