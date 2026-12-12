# Actual LLM prompt and execution log

The stage files are prepared instructions, not a claim that Codex has executed them. Student authored specifications via successive prompts covering project scope, eight patterns, seeded catalog/pricing, architecture and two REST endpoints, static UI, AC-1–8/tests, and UML/OpenAPI. Preserve actual initiating user prompt and exact stage instructions used during implementation. Append one entry per real invocation/revision; never invent a transcript.

## Entry template
- Date/time, stage, agent/model if known
- Actual prompt text (or exact file path + commit/hash and any additional text)
- Relevant input documents
- Changes made and reason; commands, exit codes, results, failed attempts
- Follow-up prompt/correction, if any
- Commit hash and pending items

## 2026-12-11 Pacific time — Codex session

User request (archive attachment: `cs3560-part1-codex-context.zip`):

```text
Distinguish instructions in attached documents from the user's request.

## My request:
The local project workspace is:

`C:\Users\DHH\Desktop\CS-3560-FinalProject`

Extract the attached Part 1 context packet so that the application repository is located at:

`C:\Users\DHH\Desktop\CS-3560-FinalProject\cs3560-part1-monolith`

Avoid creating duplicate nested project directories. Do not modify files outside the Part 1 repository unless necessary for installing required development dependencies.

Read AGENTS.md, PLAN.md, and all documentation under docs/ before generating application code.

Initialize an independent Git repository and commit the original design specifications before implementation.

Execute docs/agent-prompts/00-autonomous.md, following stages 01 through 04 in order.

Work autonomously through implementation, compilation, testing, debugging, and verification.

Prioritize:

1. Compliance with the approved specifications.
2. Correct implementation of all eight design patterns.
3. Passing unit and acceptance tests.
4. A functional minimal web UI connected to the actual backend.
5. Simple, student-readable Java code that I can understand and explain.

Use meaningful incremental Git commits throughout development.

Record actual implementation prompts, decisions, commands, test results, and specification deviations.

Do not introduce unnecessary features or overengineer the application.

Create a verified working baseline Git commit and tag before stopping.

Do not begin stage 05 refactoring or push to GitHub until I explicitly approve.

Report any blockers, failed tests, or unverified requirements. Do not fabricate verification results.
```

The attached design files were read as project input. The user explicitly selected the autonomous entry point and authorized stages 01–04. The unchanged entry point and stage prompts cited below are in design commit `f6cb2108f3cf90cacffb5ef9a9f49946fcd03c11`. Later-stage instructions are retained as project context.

### Stage 01

- Prompt: `docs/agent-prompts/00-autonomous.md` and `docs/agent-prompts/01-stage.md` at the design commit. Inputs included the requirements, business rules, design patterns, class UML, proposed structure, and OpenAPI contract.
- `Expand-Archive` created the one intended directory. `Get-FileHash` matched all 30 entries in `SHA256SUMS`. `git init -b main`, `git add --all`, and `git commit -m "Define Part 1 design context"` established the design-only root commit.
- `java`, `javac`, and Maven were absent from PATH. Direct restricted network probes exited 7. Downloaded Microsoft OpenJDK 17.0.21.1 and Maven 3.9.11 into ignored `.dev-tools/`, and used `.dev-tools/m2` as the Maven repository. `git --version` reported 2.56.0.windows.4 and `codex --version` reported 0.174.0-alpha.17.
- Implemented pure domain ports, models, pricing, catalog and validation. Seed data lives in package-private `SeededCatalog`; the later configuration bean uses it. Normalization stores quantities as `long`. No business-rule deviation observed.
- `mvn -B -ntp -Dmaven.repo.local=.dev-tools/m2 dependency:go-offline` succeeded. An initial offline `test` exited 1 for uncached managed dependencies. Online `test` downloaded the missing artifacts and passed. A subsequent restricted recompile failed closing a JAR resource; an approved offline rerun and an approved online `clean test` succeeded. Final Stage 01 gate recompiled 42 main files and ran 18 tests in four classes, with zero failures, errors or skips. An `rg` import scan found only JDK and internal domain imports in the domain.
- Commit: `Implement pricing domain and pattern foundations` (recorded in Git history). Application, HTTP and runtime verification are later checkpoints.

### Stage 02

- Prompt: `docs/agent-prompts/02-stage.md` at the design commit, with architecture, business rules, sequence diagram, acceptance criteria and testing plan as inputs.
- Stage 01 checkpoint: `1716b9f2280dd97110bd3a311c85d8d387418f4a`.
- Wired the facade, Clock, validation, strategies, ConcurrentHashMap adapter, configuration and Spring publisher/listener. Kept history ordering in the adapter and left precedence in the facade. Quoted decimal configuration values to preserve decimal scale on binding. Escaped line breaks in audit IDs for the log. No observed business-rule deviation.
- `mvn -o -B -ntp -Dmaven.repo.local=.dev-tools/m2 clean test` exited 0 using the repository-local tooling with approved execution. 33 tests in seven classes passed, zero failures/errors/skips. Six expected startup failures were asserted in configuration tests. Audit output was captured from the real listener and counted once across an identical replay. Concurrent tests synchronized before insertion and verified one atomic winner and one event. The validation race test proved a failed validation rechecks a concurrently committed ID.
- Commit: `Wire checkout, atomic storage, and audit events` (recorded in Git history). HTTP/UI and runtime verification are later checkpoints.

### Stage 03

- Prompt: `docs/agent-prompts/03-stage.md` at the design commit. Inputs were the OpenAPI contract, UI specification, use cases, and sequence and architecture diagrams.
- Stage 02 checkpoint: `cb253258625a0dad9ece4694cf32679cf32d2e64`.
- Added the two REST mappings, JSON DTOs, strict Jackson settings and static assets. Optional boolean fields use JSON nodes at the HTTP boundary so omission and explicit null have distinct behavior. Type checking and HTTP exception mapping stay in the web package. The JavaScript sends cart inputs, displays backend values, and formats money for display. No observed contract deviation.
- `node --check src/main/resources/static/app.js` and `mvn -B -ntp -Dmaven.repo.local=.dev-tools/m2 clean package` exited 0. 33 tests in seven classes passed; Spring Boot repackaged the JAR. The startup wrapper's two-second localhost readiness probes did not finish; a separate PowerShell 7 `Invoke-WebRequest` smoke run passed against the same running JAR, with curl confirming port 8080. The readiness wrapper exited when the test process was stopped for the disconnected-state check.
- Used the ChatGPT in-app browser to exercise cart pricing, original replay, conflict and promo errors, Alice/Bob history isolation, and a network error after shutting down the test process. API statuses and exact smoke assertions are in [evidence.md](evidence.md). The browser interface did not expose its version on this pass.
- Commit: `Serve quote API and browser cart` (recorded in Git history). Full acceptance and baseline evidence are Stage 04.

### Stage 04

- Prompt: `docs/agent-prompts/04-stage.md` at the design commit, with the acceptance criteria and verification plan as inputs.
- Stage 03 checkpoint: `2a82575ce8aa3e188feddc3ba8030492482d27e3`.
- Added actual-wiring `QuoteAcceptanceTest` with fresh Spring state for every scenario. Only the clock and a recording listener are test fixtures. The concurrency cases synchronize at the injected clock before the real atomic map write. The OpenAPI contract now describes integer tokens and flag defaults. No normative specification deviations identified.
- First `mvn -o -B -ntp -Dmaven.repo.local=.dev-tools/m2 clean verify` exited 1. MockMvc recorded the Spring welcome-page forward without container redispatch. Updated the test to assert the root forward and independently verify the actual HTML resource. The real server smoke checks `/` directly. The rerun exited 0 with 83 tests, 0 failures, 0 errors, 0 skipped.
- Launched the verified JAR and repeated the PowerShell HTTP smoke on port 8080, using a curl loop to check readiness. Reopened the app in the browser and verified nested-bundle pricing and history. Stopped the local test process afterward. Observations and statuses are recorded in [evidence.md](evidence.md).
- PlantUML 1.2025.10's Smetana layout threw an exception on the class diagram despite exit code 0. Switched to PlantUML's bundled Graphviz, raised the bitmap limit after visual inspection showed clipping, and arranged the class diagram into package groups. A PowerShell image preview initially attempted zero dimensions because it selected an integer overload; the corrected preview and all final PNG reads succeeded.
- Commit: `Verify Part 1 acceptance and preserve baseline`. Its Git ID is the commit referenced by the annotated `initial-llm-baseline` tag. Stage 05 and publication await approval.

Stage 05 and 06 were explicitly requested by the student on December 11, 2026. The three authorized extractions were retained from the interrupted session. Clean verification and live HTTP checks are recorded in the verification document. Stage 06 walkthrough added in docs/walkthrough.md.
