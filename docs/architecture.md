# Architecture and class responsibilities

Single executable Spring Boot process, same-origin static browser assets and two REST endpoints. All Java components communicate in process. Dependency direction: web -> application -> domain; infrastructure -> domain/application to implement ports and wire beans. Domain imports only JDK types; no dependency on outer layers. Spring annotations acceptable on web, application wiring and infrastructure; domain remains framework-independent. Use constructor injection. Prefer domain objects rather than HTTP DTOs across inner boundaries.

| Class | Responsibility / dependencies |
|---|---|
| CartController | POST and GET; maps validated HTTP DTOs to domain command; delegates CheckoutService; no pricing logic. |
| QuoteRequest, CartItemRequest | Web JSON request records; strict JSON shape/type validation. |
| QuoteJsonConfig | Configures strict Jackson deserialization for the web boundary. QuoteRequest distinguishes omitted fulfillment flags from explicit JSON null values. |
| QuoteResponse | Web record mapping immutable Quote to documented fields; no calculation. |
| ApiError, GlobalExceptionHandler | HTTP mapping: INVALID_REQUEST, OUT_OF_STOCK, INVALID_PROMO -> 400; ITEM_NOT_FOUND -> 404; REQUEST_ID_CONFLICT -> 409; unexpected errors safe generic 500, no stack trace. |
| CheckoutService | Facade: normalize, replay check, chain validation, pricing strategy selection, cost decoration, tax/weight, build quote, atomic store, event; customer history filtering/order (or delegate via store contract). |
| QuoteCommand, CartLine, NormalizedRequest | Immutable domain inputs and canonical request identity; NormalizedRequest.from(command) performs structural validation and normalization before lookup. |
| Quote, StoredQuote | Immutable quote response snapshot and paired normalized request. |
| CatalogItem, Product, ProductBundle | Pure Composite with recursive price, weight and leaf demand. |
| ProductCatalog | Immutable seeded lookup and leaf stock access; throws ITEM_NOT_FOUND on absent ID; no external API. |
| CartContext | Immutable validated/resolved view of normalized cart, subtotal, weight and aggregated demand; used by validation and pricing (may be created during stock handler). |
| ValidationHandler + concrete handlers | Domain validation chain described in design-patterns.md; passes/returns context, fail fast. Cart handler checks structural/domain invariants; stock handler resolves items and computes context; promo handler checks eligibility. |
| PricingStrategySelector, DiscountCreator hierarchy | Select correct creator by context, then create discount strategy. |
| DiscountStrategy, TaxStrategy, CostComponent hierarchies | Pure pricing algorithms and composable fees. |
| PricingSettings | Immutable pure domain pricing values, validated. |
| QuoteStore | `findByRequestId`, atomic `saveIfAbsent` returning winner (empty if inserted), `findByCustomerId` snapshot. |
| QuoteEventPublisher | Domain port for quote event; event object pure Java. |
| InMemoryQuoteStore | ConcurrentHashMap adapter; atomic insertion and snapshot retrieval. |
| SpringQuoteEventPublisher, QuoteAuditListener | Bridge to Spring ApplicationEventPublisher and @EventListener for audit logging. |
| PricingProperties, ApplicationConfig, SeededCatalog | Bind/validate configuration, construct the seed graph, chain, creators, strategies, Clock.systemUTC(), checkout and other beans. |

Domain exception subclasses may extend a single DomainException carrying stable code/message: InvalidRequestException, ItemNotFoundException, OutOfStockException, InvalidPromoException, RequestIdConflictException. A safe fallback 500 is not an extra business feature. Spring JSON parsing errors and missing customer query param also become INVALID_REQUEST. Configure response to never expose internal stack traces. For exact path/schema see openapi.yaml. Class names from pattern specification are intentional; any changes to supporting class names or signatures must be reflected in diagrams/docs and justified. No extra business endpoints.
