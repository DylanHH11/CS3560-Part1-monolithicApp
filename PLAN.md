# Implementation checkpoints

- [x] Design context specified (no implementation).
- [x] 01: domain contracts, seeded catalog, patterns, pure unit tests, pinned build.
- [x] 02: application orchestration, atomic persistence, configuration, Spring event adapter, tests.
- [x] 03: web endpoints, exception mapping, static UI, actual smoke checks.
- [x] 04: full unit and MockMvc acceptance suites, concurrent tests, browser checklist, verified baseline commit/tag.
- [ ] Student reviews baseline evidence and approves specific refactoring proposals.
- [ ] 05: genuine behavior-preserving Clean Code refactor; full regression, documentation and rendered UML; refactor commit.
- [ ] 06: implementation-specific walkthrough, demo commands, final audit and student-approved publication.

For each stage append actual command, result, test counts, source changes, deviations, unresolved items and commit hash (if any). A checkbox is not evidence. No green baseline tag while a required gate is failing; report missing manual checks separately.

- 01: Original design at `f6cb2108f3cf90cacffb5ef9a9f49946fcd03c11`. `mvn -B -ntp -Dmaven.repo.local=.dev-tools/m2 clean test` passed 18 tests in four classes, no failures, errors or skips. Domain patterns, normalization and seed graph landed in `Implement pricing domain and pattern foundations`. Repository-local development tools were needed. See [prompt and execution log](docs/prompts.md) for recovered build attempts; the application, HTTP and UI remain for the next stages.
- 02: `mvn -o -B -ntp -Dmaven.repo.local=.dev-tools/m2 clean test` passed 33 tests in seven classes with no failures, errors or skips. Verified concurrent winners, the validation-race recheck, Spring logging and invalid configuration. Changes landed in `Wire checkout, atomic storage, and audit events`. No observed business-rule deviation. HTTP and browser verification remain.
- 03: `mvn -B -ntp -Dmaven.repo.local=.dev-tools/m2 clean package` passed 33 tests and produced an executable JAR. The actual HTTP smoke and browser workflows passed. Changes landed in `Serve quote API and browser cart`. See [verification evidence](docs/evidence.md) for statuses and the recovered readiness issue. No observed contract deviation. Full MockMvc acceptance and clean verification remain.
- 04: `mvn -o -B -ntp -Dmaven.repo.local=.dev-tools/m2 clean verify` passed 83 tests in eight classes, 0 failures/errors/skips. All ACs, live server smoke and browser checklist passed. Four UML PNGs rendered and opened. See [verification evidence](docs/evidence.md) for the corrected static-page test and diagram rendering. Tagged commit `Verify Part 1 acceptance and preserve baseline` as `initial-llm-baseline`. Approval of Stage 05 and publication remain pending.

- Stage 05: approved refactor commit cd383d962cb257be7a104a3f83b883b707d42e70. Full regression passed. Stage 06 walkthrough is in docs/walkthrough.md. Publication awaits explicit authorization.
