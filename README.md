# CS 3560 Final Project — Part 1
## E-Commerce Cart and Pricing Engine

Design-only context packet, revised to include the student's static browser UI and exactly two business endpoints. No Java application has been implemented in this packet.

### Architecture and scope
One Spring Boot 3.x monolith on Java 17, Maven, port 8080; seeded catalog, in-memory immutable quotes, eight design patterns, plain HTML/CSS/JS served by Spring. No purchase or inventory decrement. No database, authentication or external API.

### Start with Codex
Extract this directory into a development workspace. Open a terminal here. Verify `java -version`, `javac -version`, `mvn -version`, `git --version`, `codex --version`. Initialize Git if this is a new repo (`git init -b main`, `git add .`, `git commit -m "Define Part 1 design context"`). Run `codex` and paste:

> Read AGENTS.md, PLAN.md and all docs/. Execute docs/agent-prompts/00-autonomous.md through stages 01–04. Implement and verify Part 1 according to the current specifications. Record actual evidence, preserve a verified baseline commit and tag, and stop before refactoring or pushing. Report any failed or unverified gate.

### Reading order
1. `docs/requirements.md`, `docs/business-rules.md`, `docs/architecture.md`, `docs/ui.md`
2. `docs/design-patterns.md`, `docs/structure.txt`, four `docs/*.puml` diagrams
3. `docs/use-cases.md`, `docs/acceptance-criteria.md`, `docs/openapi.yaml`, `docs/testing.md`
4. `docs/agent-prompts/`, `docs/prompts.md`, `docs/refactoring.md`, `docs/demo.md`

### Expected commands after implementation (not executed here)
`mvn clean verify`, `mvn spring-boot:run`, then open http://localhost:8080. Codex must replace this section with verified instructions, chosen pinned versions, test commands, pattern source locations, UML image links, and API examples. For final publication, student approves changes and pushes a public repository; verify anonymously accessible links. Original rubric/lecture summary supplied by student requires unit and acceptance tests, diagrams plus rendered images, staged prompts, real refactoring and a combined video (each segment strictly under 10 minutes).
