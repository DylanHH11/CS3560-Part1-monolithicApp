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

## 2026-12-11 Pacific time — Stage 04 baseline

Final command: `mvn -o -B -ntp -Dmaven.repo.local=.dev-tools/m2 clean verify` using Maven 3.9.11, JDK 17.0.21.1 and the local cache. Exit 0. Surefire reported 83 tests across eight classes, with 0 failures, 0 errors, and 0 skipped. Spring Boot produced the executable JAR. The initial run had one failure in the MockMvc welcome-page test. The rerun verified the Spring forward plus the separate HTML resource body, and the live HTTP gate confirmed the root page returned HTML inside Tomcat.

| Suite | Tests passed |
| --- | ---: |
| `NormalizedRequestTest` | 6 |
| `PricingTest` | 5 |
| `ApplicationConfigTest` | 7 |
| `CheckoutServiceTest` | 6 |
| `SeededCatalogTest` | 3 |
| `ValidationChainTest` | 4 |
| `InMemoryQuoteStoreTest` | 2 |
| `QuoteAcceptanceTest` | 50 |

### Acceptance criteria

All rows passed in [QuoteAcceptanceTest.java](../src/test/java/com/example/pricing/web/QuoteAcceptanceTest.java).

| ID | Test method | Result |
| --- | --- | --- |
| AC-1 | `ac1_bundleWithGiftWrap` | 200, exact numeric fields at the required scale, one quote and one event |
| AC-2 | `ac2_mouseWithoutExtras` | 200, exact $32.48 total and zero discount and fees |
| AC-3 | `ac3_unknownSkuNoSideEffects` | 404 for unknown/case/space variants; no quote or event |
| AC-4 | `ac4_invalidPromoNoSideEffects` | 400 `INVALID_PROMO`; no quote or event |
| AC-5 | `ac5_identicalReplayOneQuoteOneEvent` | Identical original response across raw and normalized replay, one quote and event |
| AC-6 | `ac6_customerHistoryNewestFirst` | Exact customer filter, timestamp descending, UUID string ascending on ties |
| AC-7 | `ac7_invalidCartAndStock` | 400 for empty, invalid quantities and excessive aggregate stock; no quote or event |
| AC-8 | `ac8_conflictingReplayPreservesOriginal` | 409 before catalog, stock or promo validation; 400 for malformed replay; original intact |

The acceptance suite also exercised strict JSON and flag input, safe 500 responses, empty history, nested bundles, promo eligibility, static assets, the two business mappings, six identical concurrent POSTs and two conflicting concurrent POSTs. The service tests separately forced the validation-failure race and verified the already committed request took precedence.

### Final live checks

- Started the verified JAR on loopback with `java -jar target/cs3560-part1-monolith-1.0.0.jar --server.address=127.0.0.1` and temporary Tomcat access logging. Used `curl.exe -f -s -o NUL --max-time 2 http://127.0.0.1:8080/` for readiness. The PowerShell 7.7.0 smoke used `Invoke-WebRequest -SkipHttpErrorCheck` on the three static paths and both API paths and repeated every Stage 03 assertion above. Audit output contained exactly three insert lines for three new smoke quotes. The smoke script and command output from this run are in the locally ignored `.dev-tools/` directory.
- In the reloaded browser, BUNDLE-200 with both services and BULK10 displayed HTTP 200, $153.15, and 1.3 kg. The history request returned HTTP 200 with one matching quote. The local access log captured the browser user agent `Chrome/158.0.0.0`. The full browser checklist including the offline case passed in Stage 03 against the same application source. The temporary Stage 04 process was stopped after verification.
- A sample for replay and conflict verification is in the [README](../README.md). Use a fresh server or a unique request ID.

### UML and Git

- Ran PlantUML 1.2025.10 with its bundled Graphviz 2.44.1. From PowerShell, set `$env:PLANTUML_LIMIT_SIZE = '8192'`, then run `java -jar .dev-tools/plantuml-1.2025.10.jar -charset UTF-8 -failfast2 -tpng -o diagrams 'docs/*.puml'`. All four PNGs were rendered and opened. The class diagram is wide and benefits from zooming for individual class names. Earlier layout and clipping failures are in the [prompt log](prompts.md).
- The verified baseline commit is named by `initial-llm-baseline`. The original design commit remains `f6cb2108f3cf90cacffb5ef9a9f49946fcd03c11`. No observed normative specification deviations. The separate primary-course rubric, Stage 05 refactoring, Stage 06 walkthrough and publication remain outside this checkpoint.

## Stage 05 regression and personal verification

The student reported baseline BUNDLE-100 gift wrap at $122.31, identical replay, conflict 409, mouse $32.48, nested bundle $153.15, correct regional history and validation errors. Exact personal audit counts and missing or empty customer history were not supplied. Post-refactor clean verify passed 83 tests. An isolated HTTP smoke returned 200 and $122.31 for the bundle, with one matching history entry.

All reported regression tests had zero failures, errors and skips. Source hashes matched the isolated build copy. Baseline browser checks are recorded above; the student subsequently completed post-refactoring browser checks as recorded below. The existing baseline processes and Kafka offsets were preserved.

## Student post-refactoring browser verification — December 11, 2026

The student reported these personal observations between approximately 21:09 and 21:16 Pacific time using the verified refactored JAR in `stage05-verified-59f96c51`.

- Request `final-001` returned HTTP 200, total $122.31 and weight 1.2 kg. Identical replay and replay with a normalized customer ID preserved the original quote. Changing the request under the same ID returned HTTP 409.
- Request `final-002` returned HTTP 200 for the nested bundle with BULK10 and both services, total $153.15 and weight 1.3 kg.
- An aggregate stock violation returned HTTP 400 `OUT_OF_STOCK` for SKU-200. History contained exactly the two successful quotes, newest first.
- The terminal showed exactly two `QuoteAuditListener` insertion events.
