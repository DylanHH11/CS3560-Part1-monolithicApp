# Acceptance criteria (normative)

All scenarios use default seeded catalog and pricing, fresh state per test unless explicitly seeded. Successful quote responses are 200. Assertions compare exact decimal values, not floating point approximations. Use actual Spring wiring and in-memory store; record event count using a test listener or Spring event recording.

| ID | Given | When | Then |
|---|---|---|---|
| AC-1 | New request with 1 BUNDLE-100, giftWrap=true, no express/promo | POST quote | 200; subtotal 120.00, discount 12.00, fees 4.99, tax 9.32, total 122.31, weightKg 1.2; one stored quote, one event. |
| AC-2 | New request with 1 SKU-200, no extras/promo | POST quote | 200; subtotal 30.00, discount 0.00, fees 0.00, tax 2.48, total 32.48, weightKg 0.2; one stored quote. |
| AC-3 | New request with SKU-999 | POST quote | 404 ITEM_NOT_FOUND; no storage or event. |
| AC-4 | New request with valid in-stock cart, promo SAVE99 | POST quote | 400 INVALID_PROMO; no storage or event. |
| AC-5 | Valid new request | POST twice with same requestId and identical normalized data | Both 200, entire original quote including quoteId and createdAt returned; one stored quote, one audit event. |
| AC-6 | Three quotes for alice and one for bob, deterministic times | GET /api/quotes?customerId=alice | 200, exactly Alice's three quotes newest first; equal timestamps ordered by quoteId ASC; no Bob quote. |
| AC-7 | Empty cart, invalid quantities, or insufficient stock (separate cases) | POST quote | 400 INVALID_REQUEST for empty/invalid quantity; 400 OUT_OF_STOCK for insufficient aggregated stock; no quote/event. |
| AC-8 | Original stored quote | POST structurally valid changed request data with same requestId | 409 REQUEST_ID_CONFLICT; original unchanged; exactly one stored quote and one original event. |

Supplemental checks (not new numbered ACs): malformed/missing IDs and JSON -> 400; missing/blank history customerId -> 400; no history -> []; nested BUNDLE-200 and both extras exact totals; promo absent/blank/eligible BULK10 and ineligible BULK10; threshold boundary; normalization across reordered/duplicate lines and default flags; concurrent identical and conflicting requests; case-sensitive catalog; startup config rejection; UI smoke tests. Traceability: UC-2/3/4/5 -> AC-1–5,7,8; UC-6 -> AC-6; UC-1 and UI -> browser checks.
