# Demonstration plan (verify commands against final code)

Start with `mvn clean verify`, `mvn spring-boot:run`; open http://localhost:8080. Use browser for live demonstration. Run from fresh state or unique demo IDs. No need for API tool, but example JSON below can be used with curl/Postman if desired.

POST /api/carts/quotes, Content-Type: application/json:
```json
{"requestId":"demo-001","customerId":"alice","items":[{"itemId":"BUNDLE-100","quantity":1}],"giftWrap":true,"expressShipping":false}
```
Expected 200 total 122.31, weight 1.2; repeat same request -> same quote ID/time; change quantity to 2 with same ID -> 409. New ID with SAVE99 -> 400. New ID for one mouse -> 32.48; GET /api/quotes?customerId=alice -> two Alice quotes, newest first. Show logs and actual test results. Optional nested bundle with both fees -> 153.15.

## Video outline (target 8:30, strictly <10 minutes)
- 0:00–0:40: Problem, scope and architecture.
- 0:40–2:30: Live browser quote, replay/conflict, invalid promo and history.
- 2:30–6:15: Trace actual request through controller/facade; show all eight patterns, code roles and diagram relationships, actual atomic store and audit event.
- 6:15–7:15: Unit and acceptance test evidence mapped to AC IDs.
- 7:15–8:30: Real baseline-to-refactor diff and maintainability benefit.

After implementation, stage 06 creates exact file/method walkthrough with verified commands and screenshots only if actually captured. Student should personally run and understand it before recording. No fake live results. Combined submission with Part 2 must be at most 20 minutes, each segment strictly below 10.
