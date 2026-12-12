# CS 3560 Final Project — Part 1
## E-Commerce Cart and Pricing Engine

Build a cart from the fixed catalog, generate an immutable pricing quote, and retrieve quotes by customer ID. A single Spring Boot application serves the UI and the two business endpoints. Quotes are stored in memory and cleared on restart.

### Build and run

From the repository root, use JDK 17 and Maven. The verified build used Microsoft OpenJDK 17.0.21.1, Maven 3.9.11, Spring Boot 3.5.16, and JUnit Jupiter 5.12.2.

```sh
mvn clean verify
java -jar target/cs3560-part1-monolith-1.0.0.jar --server.address=127.0.0.1
```

Open the cart on port 8080. To run only the wired acceptance suite, use `mvn -Dtest=QuoteAcceptanceTest test`. To see the baseline in Git, run `git show initial-llm-baseline`. [Cart page](http://localhost:8080/)

On the original Windows workspace, open PowerShell in this repository and use the existing local Java and Maven:

```powershell
$tools = (Resolve-Path '.dev-tools').Path
$env:JAVA_HOME = Join-Path $tools 'jdk-17.0.21.1+2'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
& (Join-Path $tools 'apache-maven-3.9.11/bin/mvn.cmd') '-Dmaven.repo.local=.dev-tools/m2' clean verify
java -jar target/cs3560-part1-monolith-1.0.0.jar --server.address=127.0.0.1
```

### Try the API in PowerShell

```powershell
$base = 'http://localhost:8080'
$request = @{
    requestId = 'demo-001'
    customerId = 'alice'
    items = @(@{ itemId = 'BUNDLE-100'; quantity = 1 })
    giftWrap = $true
}
$body = $request | ConvertTo-Json -Depth 4
Invoke-RestMethod -Method Post -Uri "$base/api/carts/quotes" -ContentType 'application/json' -Body $body
Invoke-RestMethod -Uri "$base/api/quotes?customerId=alice"
```

This quote totals $122.31 and weighs 1.2 kg. Resubmit the same request to see the original quote ID and creation time. Change the quantity and retain `demo-001` to see HTTP 409. Use a fresh request ID to generate a different quote. See the [OpenAPI contract](docs/openapi.yaml) and [demo scenarios](docs/demo.md).

### Design and verification

- Follow `CartController.generateQuote` into `CheckoutService.generateQuote` to trace normalization, validation, pricing, storage, and audit publication. See all eight [pattern source locations](docs/design-patterns.md#implementation-locations).
- UML source and PNG: [architecture](docs/architecture.puml) · [PNG](docs/diagrams/architecture.png), [class](docs/class-diagram.puml) · [PNG](docs/diagrams/class-diagram.png), [sequence](docs/sequence-diagram.puml) · [PNG](docs/diagrams/sequence-diagram.png), [use case](docs/use-case-diagram.puml) · [PNG](docs/diagrams/use-case-diagram.png).
- The baseline includes [test evidence and AC mappings](docs/evidence.md), the [implementation prompt log](docs/prompts.md), and [stage checkpoints](PLAN.md). `SHA256SUMS` describes the original packet in design commit `f6cb210`.
