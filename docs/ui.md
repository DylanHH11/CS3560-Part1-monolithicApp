# Minimal static UI

Files: `src/main/resources/static/index.html`, `style.css`, `app.js`. Spring serves `/`; no frontend framework, separate process, build pipeline or extra business endpoint.

Page includes labeled customer ID and editable request ID with Generate New ID button (use crypto.randomUUID where supported, fallback to locally generated unique ID); fixed five catalog entries with display prices $60, $30, $15, $120, $135 and quantity inputs; zero/blank means not selected, positive selections become items. Promo input, gift/express checkboxes, Generate Quote button; pricing breakdown subtotal/discount/fees/tax/total/weight; history button and simple table of prior quotes; actual HTTP status code and backend error code/message. Keep requestId unchanged after a quote or error; only user edits/generates new ID. Keep customer ID editable. Fixed display catalog is not pricing authority. No JS tax, discount, subtotal, total, stock eligibility or promo rule calculation. Browser may use basic input affordances, but API must independently validate everything.

## Flow
1. On page load display fixed catalog, editable customer and request fields. User sets quantities, optional fields and clicks Generate Quote.
2. JS constructs request JSON with selected IDs and integer quantities, sends same-origin POST `/api/carts/quotes` via fetch with Content-Type application/json. Do not auto-regenerate request ID. Handle actual HTTP status and JSON; display returned quote fields verbatim or format for display (no calculations). Clear stale quote on error; display code/message using textContent, not raw injected HTML.
3. User repeats unchanged request -> same quoteId/createdAt, HTTP 200. Change a quantity with same requestId -> HTTP 409, original still retained. New ID permits new quote.
4. Retrieve history via GET `/api/quotes?customerId=` + encodeURIComponent(customerId); display returned order unchanged and show actual status. Empty array renders an empty-state message. Missing/blank customer -> backend 400. Do not auto-query all customers.
5. Handle network failures separately (no invented HTTP status); avoid stale results; use readable form labels, visible errors, accessible table headings, basic responsive layout.

Browser checks in testing.md supplement automated tests. Static assets GETs are not business endpoints.
