# Use cases

Primary actor: Customer (unregistered, identified by a supplied customer ID). The system is not a separate human actor; internal audit listener is a component. Common precondition: application running, seeded catalog and valid pricing configuration loaded.

## UC-1 — Construct cart
Actor: Customer. Preconditions: browser at `/`. Normal flow: view five fixed catalog entries; enter customer/request IDs (or generate new ID), choose quantities, promo and optional fulfillment services; modify selections as desired. Alternative: zero/blank quantity omits a line, invalid selections may be rejected by backend upon submission. Postconditions: cart remains client-side; no quote or inventory changes.

## UC-2 — Generate quote
Actor: Customer. Preconditions: cart composed and request submitted. Normal flow: POST; normalize and check request ID; execute UC-3 then UC-4; construct immutable quote; atomic store; execute UC-5 only for new insertion; return 200 and display price/weight/status. Alternatives: malformed input 400; unknown product 404; invalid stock/promo 400; identical replay 200 original quote; conflicting reuse 409. Concurrent requests resolve against atomic winner. Postconditions: exactly one stored quote for a successful unique ID; failures never insert or publish; no stock decrement.

## UC-3 — Validate cart (included by UC-2 for new requests)
Actor: Customer, via system. Preconditions: structurally valid normalized new request. Normal flow: cart handler checks invariants; stock handler resolves all catalog IDs and aggregates leaf requirements, computes subtotal/weight; promo handler accepts absent/eligible BULK10. Alternatives: empty/invalid cart 400 INVALID_REQUEST; unknown SKU 404 ITEM_NOT_FOUND; insufficient aggregate stock 400 OUT_OF_STOCK; invalid/ineligible promo 400 INVALID_PROMO. Postconditions: validated CartContext or error; no side effects.

## UC-4 — Calculate pricing (included by UC-2 for validated new requests)
Actor: Customer, via system. Preconditions: UC-3 succeeds. Normal flow: compute recursive subtotal; select creator/discount strategy; subtract discount; wrap optional fee decorators; compute tax and final total; retain independent weight. Alternatives: no bulk eligibility -> NoDiscount; eligible no promo -> BulkDiscount; eligible BULK10 -> PromoDiscount; neither/either/both extras. Postconditions: computed quote candidate; no state mutation until insert.

## UC-5 — Audit newly stored quote (conditional extension of UC-2)
Actor: Customer, indirectly. Preconditions: atomic insertion succeeds. Normal flow: CheckoutService publishes immutable QuoteGeneratedEvent through port; Spring bridge dispatches to QuoteAuditListener; listener logs identifiers. Alternatives: replay/conflict/validation error -> no publication; non-durable logging, no cross-restart guarantee. Postconditions: one event per insertion during normal runtime.

## UC-6 — Retrieve quote history
Actor: Customer. Preconditions: app running. Normal flow: enter customerId; GET `/api/quotes?customerId=alice`; return only exact normalized matching customer, sorted timestamp DESC then quoteId ASC; show table and status. Alternatives: no matches -> 200 []; missing/blank customer ID -> 400 INVALID_REQUEST. Postconditions: storage unchanged, no audit event.
