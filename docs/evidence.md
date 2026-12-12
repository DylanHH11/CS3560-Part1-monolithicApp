# Verification evidence
Design-only packet. Implementation, compilation, tests, server checks, browser checks, rendering, Git baseline and refactoring are NOT executed yet. Codex must append observed commands, exit codes, test totals, AC results, runtime responses, file locations and blockers at each stage; do not overwrite failures or claim unexecuted checks.

## 2026-12-11 Pacific time — Stage 01 to Stage 03

- Stage 01 clean test: 18 tests in four classes, zero failures, errors, or skips. Stage 02 offline clean test: 33 tests in seven classes, zero failures, errors, or skips. Build attempts and recoveries are in [prompts.md](prompts.md).
- Stage 03 clean package: 33 tests in seven classes, zero failures, errors, or skips. `java -jar target/cs3560-part1-monolith-1.0.0.jar --server.address=127.0.0.1` started Tomcat on port 8080. After separate readiness confirmation, a PowerShell 7 smoke session used `Invoke-WebRequest -SkipHttpErrorCheck` to assert the responses below. All checks passed; the corresponding server log had exactly three insert audit lines for the three new smoke quotes.

| Live check | Observed |
| --- | --- |
| GET `/`, `/style.css`, `/app.js` | 200 each; HTML, CSS and backend-connected JavaScript found |
| POST one BUNDLE-100 with gift wrap | 200; 120.00 subtotal, 12.00 discount, 4.99 fees, 9.32 tax, 122.31 total, 1.2 kg |
| POST identical payload; then changed quantity with same ID | 200 with byte-identical response; 409 `REQUEST_ID_CONFLICT` |
| POST invalid promo, unknown SKU, excessive bundle count | 400 `INVALID_PROMO`; 404 `ITEM_NOT_FOUND`; 400 `OUT_OF_STOCK` |
| POST string quantity or explicit null flag | 400 `INVALID_REQUEST` in each case |
| POST mouse with flags omitted; POST nested bundle with both extras and BULK10 | 200, 32.48 total; 200, 153.15 total, 19.98 fees, 1.3 kg |
| GET Alice history; GET unused customer; GET without filter | 200 with mouse then bundle only; 200 with `[]`; 400 `INVALID_REQUEST` |

Browser smoke in the ChatGPT in-app browser at `http://127.0.0.1:8080/`: verified five catalog entries, editable IDs and Generate New ID, AC-1 breakdown, identical ID/time on replay, one history row after the replay and 409 conflict, 400 `INVALID_PROMO` with no new row, $32.48 mouse quote, Alice history newest-first with Bob excluded, and real status/error text. After stopping the same test server, Load Customer History cleared stale rows and displayed “Network error. The server could not be reached.” without an HTTP status. A browser version query was unavailable on this pass.
