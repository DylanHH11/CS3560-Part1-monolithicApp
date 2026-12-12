# Specification decisions and open verification

User decisions override earlier context: exactly two business endpoints (no product endpoint or unrestricted history), static fixed catalog browser UI, seeded prices/weights/stock, automatic bulk/BULK10 no stacking, exact response fields, immutable quotes and Clock, normalized idempotency and conflict, AC-1–8, eight patterns with real Factory Method and Observer abstraction.

Minor architectural clarifications authored in packet: trim customer/request IDs and promo (case-sensitive), aggregate/sort equivalent line items, global ID namespace, omitted flags false and null flags invalid, reject unknown fields, stable quoteId ascending tie-breaker, config validation ranges, general safe 500, race failure recheck, UUID quote IDs. These are proposed implementation defaults for review, not additional professor requirements. The user can revise before running Codex. No extra endpoint or pattern. The storage adapter may be interpreted as architectural rather than strict GoF; seven other patterns remain. Exact $100 threshold is tested directly, since seeded subtotal increments are $15. In-memory storage/event logging is not durable. Original assignment/lecture details are based on supplied consolidated brief; primary rubric not independently verified. Diagram source is editable; rendering and final implementation alignment must be verified during Codex stages. No implementation is included.

## First implementation

- Pinned Spring Boot 3.5.16. Its dependency management supplies JUnit Jupiter 5.12.2. Used Microsoft OpenJDK 17.0.21.1 and Maven 3.9.11 for verification.
- Canonical line totals and recursive leaf demand use checked `long` arithmetic. `SeededCatalog` constructs the immutable graph for `ApplicationConfig`; `InMemoryQuoteStore` returns sorted immutable snapshots.
- `QuoteJsonConfig` configures strict Jackson scalar/field handling. Boolean flags use JSON nodes in the HTTP request record to distinguish omitted values from explicit nulls. All inner layers receive typed values. Jackson treats tokens such as `1.0` as decimals, so integer-only quantity inputs reject them.
- The audit listener escapes carriage returns and newlines in logged IDs. The quote itself preserves the normalized IDs as specified.
- No normative specification deviations identified in stages 01–04. The separate approval milestones remain in [PLAN.md](../PLAN.md).
