# Project context, requirements and scope

The customer constructs a shopping cart from a predefined catalog of individual products and nested bundles, requests a pricing quote, optionally supplies a promo and fulfillment services, and retrieves prior quotes by customer ID. This is a pricing subsystem, not an online store. The student owns architecture and specifications; Codex implements in stages. Demonstrate all eight selected patterns, automated unit/acceptance tests, real refactoring and code comprehension.

## Functional requirements
| ID | Requirement |
|---|---|
| FR-01 | Maintain five seeded catalog entries; recursively calculate product/bundle price, weight and underlying stock demand. |
| FR-02 | Client-side cart selection and quantity inputs; submit customer/request IDs and items. |
| FR-03 | Validate nonempty cart, nonblank IDs, item IDs, quantities, aggregated stock and promo eligibility. |
| FR-04 | Automatically apply bulk discount when eligible; optional BULK10 uses same discount, no stacking. |
| FR-05 | Compute configured tax after discount and fulfillment fees; round as specified. |
| FR-06 | Apply gift wrap and express shipping independently, once per cart. |
| FR-07 | Return immutable detailed quote with the exact fields in API contract; separately calculate total weight. |
| FR-08 | Store quotes in memory; retrieve only specified customer's quotes, newest first with stable tie-breaker. |
| FR-09 | Atomic idempotency by requestId: equivalent normalized replay returns original quote, conflicting data returns 409. |
| FR-10 | Publish exactly one audit event for each newly inserted quote; no event for replay or failed validation. |
| FR-11 | Two business REST endpoints only; consistent errors with code/message. |
| FR-12 | Static browser UI at `/`, using the two endpoints and displaying real status/errors; no JS business calculations. |

## Nonfunctional requirements
| ID | Requirement |
|---|---|
| NFR-01 | Java 17, Maven, Spring Boot 3.x, JUnit 5; one executable application on port 8080. |
| NFR-02 | Four top-level packages: web, application, domain, infrastructure; pure Java domain. |
| NFR-03 | Eight functioning, documented patterns; extensible, focused and testable business code. |
| NFR-04 | BigDecimal prices/weight; deterministic rounding; validate configuration at startup. |
| NFR-05 | Atomic insertion, immutable request snapshots/quotes, injected Clock and deterministic history ordering. |
| NFR-06 | Meaningful HTTP errors without stack traces; no actual user authentication or access control. |
| NFR-07 | Unit and actual-wiring MockMvc acceptance tests; state isolation; reproducible build/run instructions. |
| NFR-08 | Editable PlantUML source and rendered images; OpenAPI 3.0.3 contract; traceable staged prompts and documented baseline/refactoring. |
| NFR-09 | Minimal accessible browser UI using same-origin fetch, HTML/CSS/JS only. |

## Scope boundaries
In scope: fixed catalog, nested bundles, validation, discounts, tax, optional fees, quote persistence/history, duplicate handling, audit logging, minimal web page. No checkout purchase, payment, account registration, database, inventory reservation/decrement, actual shipping, external APIs, separate frontend app, Node.js, framework or cloud deployment. No catalog REST endpoint; fixed UI display values only. No all-customer history endpoint. Prices are USD; taxes are educational, not jurisdiction-specific. In-memory state is lost on restart. History customer ID is a filter, not security.

## Completion criteria
All FR/NFR and AC-1–8 verified, eight patterns with locations and justification, automated unit and acceptance tests plus browser smoke checks, rendered UML, current contract, real prompt log, verified baseline and meaningful approved refactor with before/after evidence, public GitHub repository and verified setup. Part 1 video segment strictly under 10 minutes; combined submission at most 20 minutes. These rubric details come from the student's consolidated assignment/lecture brief, not independently inspected primary assignment slides.
