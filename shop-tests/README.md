# shop-tests — Lab-06: Testing in Java Web Applications (JUnit, Mockito)

Spring Boot 4.1.1 · JUnit 6.1.3 · Mockito 5.23 · AssertJ · Testcontainers · JaCoCo 0.8.14 · JDK 25

## CI Status

GitHub Actions workflow: [`.github/workflows/ci.yml`](../.github/workflows/ci.yml) — [Green CI run #48558248382](https://github.com/Viris168/I4-SE-G2/actions/runs/48558248382) · [All workflow runs](https://github.com/Viris168/I4-SE-G2/actions/workflows/ci.yml)

Runs `./mvnw -B --no-transfer-progress verify` on `ubuntu-latest` (Temurin JDK 25, Docker enabled for `ProductRepositoryPostgresIT`) and uploads `surefire-reports`, `failsafe-reports`, and `target/site/jacoco` on every push and pull request.

## How to run

```bash
# Run the application (port 8080; /api/** requires a Bearer JWT, GET /products/** is public)
./mvnw spring-boot:run

# Run unit, slice, regression, and Pact contract tests (Surefire; excludes @Tag("e2e") by default)
./mvnw test

# Run full verification: unit/slice tests + *IT integration tests (Failsafe) + JaCoCo report & 80% line-coverage gate
./mvnw verify

# Challenge — install Playwright Chromium once, then run the @Tag("e2e") browser test
./mvnw exec:java -Dexec.classpathScope=test -Dexec.mainClass=com.microsoft.playwright.CLI -Dexec.args="install chromium"
./mvnw -q test -Dgroups=e2e                                       # self-contained @SpringBootTest(RANDOM_PORT)
./mvnw -q test -Dgroups=e2e -Dshop.url=http://localhost:8080      # or against a running spring-boot:run instance

# Challenge — run regression suite, Pact contract test, or PIT mutation analysis individually
./mvnw -q test -Dtest='edu.itc.shop.regression.**'
./mvnw -q test -Dtest=PriceClientPactTest
./mvnw test-compile org.pitest:pitest-maven:mutationCoverage
```

### Docker / PostgreSQL fallback

`ProductRepositoryPostgresIT` uses `@Testcontainers(disabledWithoutDocker = true)` with `@ServiceConnection` and `postgres:17-alpine`:

- **With Docker running** (e.g. locally with Docker Desktop or in GitHub Actions CI): starts a disposable PostgreSQL 17 container and executes both derived-query and PostgreSQL-native `ILIKE` tests against real Postgres.
- **Without Docker**: the class is cleanly **skipped** (not failed), and `./mvnw verify` still exits green with `ProductApiIT` running against H2 (`test` profile).

### Coverage gate

JaCoCo (`0.8.14`) instruments both Surefire (`*Test`) and Failsafe (`*IT`) executions via `@{argLine}`, generates `target/site/jacoco/index.html`, and enforces a minimum **80 %** bundle line-coverage ratio (excluding `ShopApplication` and `**/dto/*`). See [`NOTES.md`](NOTES.md) for the three least-covered classes and per-task observations.
