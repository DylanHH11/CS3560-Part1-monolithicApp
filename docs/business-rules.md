# Normative business rules

## Seeded catalog
| ID | Name | Price (USD) | Stock | Weight kg | Children |
|---|---|---:|---:|---:|---|
| SKU-100 | Keyboard | 60.00 | 20 | 0.8 | — |
| SKU-200 | Mouse | 30.00 | 20 | 0.2 | — |
| SKU-300 | Cable | 15.00 | 30 | 0.1 | — |
| BUNDLE-100 | Keyboard + two mice | 120.00 derived | derived | 1.2 derived | 1 SKU-100, 2 SKU-200 |
| BUNDLE-200 | BUNDLE-100 + cable | 135.00 derived | derived | 1.3 derived | 1 BUNDLE-100, 1 SKU-300 |

Represent children as immutable list of CatalogItem references (repeated child references encode multiplicity) or immutable quantity-bearing entries with equivalent recursive behavior. No hardcoded bundle totals or stock counters. Leaf demand is its SKU count; composite merges children's demand recursively. Multiply demand by cart line quantity and sum across all lines before comparing with each product's fixed stock. Use safe count arithmetic (long or checked addition); no inventory decrement or reservations. Fixed seeded graph is acyclic and immutable.

## Pricing configuration
`application.yml`: server.port=8080; `pricing.tax-rate: 0.0825`, `pricing.bulk-threshold: 100.00`, `pricing.bulk-discount-rate: 0.10`, `pricing.gift-wrap-fee: 4.99`, `pricing.express-shipping-fee: 14.99`. Bind and validate at startup; missing or invalid required values fail startup. Rates in [0,1], threshold >0, fees >=0 with at most two decimal places. Use exact decimal values, not doubles. Domain constructors may additionally enforce invariants; no Spring annotations in domain.

## Calculation
1. Subtotal = sum(recursive catalog price × quantity).
2. If subtotal >= threshold, discount = subtotal × bulk rate, rounded HALF_UP to 2 decimals; otherwise 0.00. Blank/omitted promo valid; exact `BULK10` valid only at or above threshold. Promo selects its own strategy with same configured discount, no additional stacking. Other codes rejected.
3. Base cost = subtotal − rounded discount. Wrap with gift wrap and/or express shipping decorators, each configured fee once per cart, in that order if both. `fees` is aggregate difference between decorated and base cost.
4. Tax = decorated amount × tax rate, HALF_UP to 2 decimals.
5. Total = decorated amount + rounded tax, HALF_UP to 2 decimals. All monetary output values are numeric decimals at scale 2 (not strings). Weight = sum(recursive weight × quantity), independently of fees or discount; exact decimal, no monetary rounding.

| Request | Subtotal | Discount | Fees | Tax | Total | Weight |
|---|---:|---:|---:|---:|---:|---:|
| 1 BUNDLE-100, gift wrap | 120.00 | 12.00 | 4.99 | 9.32 | 122.31 | 1.2 |
| 1 SKU-200 | 30.00 | 0.00 | 0.00 | 2.48 | 32.48 | 0.2 |
| 1 BUNDLE-200, both services | 135.00 | 13.50 | 19.98 | 11.67 | 153.15 | 1.3 |
| 1 SKU-100 | 60.00 | 0.00 | 0.00 | 4.95 | 64.95 | 0.8 |

## Validation and normalization
- Required nonblank requestId and customerId; required nonempty items array; each itemId is a nonblank exact case-sensitive catalog identifier, quantity integer 1–100 inclusive per submitted line. Reject null entries, missing required properties, non-integer quantities and incorrect JSON types with 400 INVALID_REQUEST. Do not silently coerce strings to integers/booleans. Optional null promo treated as omitted; optional flags omitted default false (explicit null flags rejected).
- Documented implementation clarifications (architectural defaults, not extra professor requirements): trim leading/trailing whitespace from customerId/requestId and promoCode; whitespace-only promo becomes absent; promo comparison case-sensitive. Do not trim item IDs into valid catalog IDs. Reject unknown JSON fields rather than ignore them. Whitespace-only item IDs invalid; other unmatched IDs return 404.
- Normalize structurally valid requests to immutable canonical values: trimmed IDs, promo absent or trimmed value, flags default false, items combined by identical itemId into summed quantities and sorted by ID. Preserve input-line bounds before combining. CustomerId, canonical items, promo and flags all participate in request identity; requestId is the global lookup key. Equality is structural, not raw JSON/order or hash alone. A bundle and equivalent separate leaf products are distinct cart contents. `BULK10` vs absent is distinct request data even when price equal.
- Precedence: malformed/structurally invalid input first (400); then lookup requestId: identical normalized replay returns original quote, conflicting normalized payload returns 409 before catalog/stock/promo checks. For a new ID, validation chain checks cart invariants, unknown catalog items (404), aggregate stock (400), promo eligibility (400). Unknown item precedes stock/promo when multiple issues exist. No failed request stores a quote or emits audit.
- Stock example: 10 × BUNDLE-100 requires 10 keyboards and 20 mice, accepted; 11 requires 22 mice, rejected. 10 × BUNDLE-100 + 1 SKU-200 also rejected. 1 BUNDLE-200 + 1 BUNDLE-100 requires 2 keyboards, 4 mice, 1 cable.

## Idempotency, persistence and events
Global `requestId` key maps to immutable `StoredQuote(normalizedRequest, quote)`. Use ConcurrentHashMap.putIfAbsent atomically, not check-then-put. Early read is optimization only; after successful validation/pricing, construct candidate with UUID quoteId and injected Clock.instant(), then compare returned winning entry. Winner publishes audit once and returns candidate; loser returns winning quote if equal else 409. A structurally valid conflicting request racing a valid insert may encounter domain validation before insert; if validation fails, re-read key before returning error to honor an already committed replay/conflict. No requirement to wait for an in-flight uncommitted invalid/valid request. Identical concurrent valid requests must all return same winning quote. History sorts createdAt DESC, quoteId string ASC tie-breaker; exact customer match after trim. Return immutable snapshots, never mutable map views. Default synchronous Spring listener logs quoteId, requestId and customerId; it must not throw due to ordinary logging. In-memory event notification is not a durable transactional outbox; no guarantee across process crashes. No events for replay/conflict/invalid requests.
