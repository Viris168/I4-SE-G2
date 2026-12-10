# Lab-06 notes

## Task 2: parameterized and repeated tests

Production code added in `src/main` (the starter classes were empty stubs, so Task 2 had nothing to test without them):

- `TaxTable.defaults()`: added IE 23 % and the empty country `""` 0 %, as the lab's rules list (DE 19, FR 20, IE 23, "" 0, anything else throws).
- `PricingService.discounted(net, off)`: applies a `Percent` discount via `Money.percentOff`, rounded half-up to cents.
- `Product`: JPA entity (id, unique sku, name, priceCents, stock); the constructor rejects a null or blank SKU with `IllegalArgumentException`.
- `OrderStatus`: NEW, PAID, SHIPPED, CANCELLED; `isEditable()` is true only for NEW.
- `IdGenerator.nextOrderId()`: `"ORD-"` + 8 upper-case base-36 characters from `SecureRandom`.

Observations:

- In `fixtures/tax-rates.csv` the empty country is written as `""`. With JUnit's CSV parser an unquoted empty column (`10.00,,10.00`) becomes `null`, not `""`, and `rateFor(null)` throws; a quoted empty value becomes `""` (the default `emptyValue`).
- Same rule in `@CsvSource`: the empty country has to be the quoted `''`.
- `IdGeneratorTest` keeps the issued ids in a static `Set`, as the lab asks, so the 200 repetitions can detect a collision across invocations.

Run: `./mvnw -q test -Dtest='*ParamTest,IdGeneratorTest'` (expected 221 tests; 232 with Task 1).

## Task 3: ProductService unit tests with Mockito

Production code added in `src/main` (the starter classes were empty stubs):

- `ProductService(ProductRepository, PriceClient, Clock)`: `create` (price first, then save with
  `createdAt = clock.instant()`), `get` (`ProductNotFoundException` "Product 42 not found"),
  `search` (null/blank lists all, else `findByNameContainingIgnoreCase`), `restock(id, delta)`
  (`InsufficientStockException` if the stock would drop below zero, nothing saved).
- `ProductRepository extends JpaRepository<Product, Long>` with `findByNameContainingIgnoreCase`,
  `countByPriceCentsLessThan`, `findBySku`.
- `Product`: a `(sku, name, priceCents, stock)` constructor, `createdAt` with `markCreatedAt(Instant)`, and
  `changeStock(int)`.
- `Money.ZERO`, listed in the lab's class overview but missing from Task 1.
- `MoneyFormatter(Locale).format(Money)`: `"49,90 €"` for `Locale.GERMANY`, using a plain space (the JDK's
  currency format would put a non-breaking space before `€`).
- `ProductDto(id, sku, name, priceCents, stock)` with `from(Product)`, `CreateProduct(@NotBlank sku, @NotBlank name)`,
  and messages for the two exceptions.
- `ShopApplication`: a `Clock` bean (`Clock.systemUTC()`) so `ProductService` can be injected.

Known bug left in on purpose (challenge #102): `search` does not trim the query, as the lab's starter
describes. Under "If a test reveals a genuine bug, write it down; the challenge is where you fix bugs", the
fix belongs to the regression test `bug102_...`. `restock` already rejects every negative result, because
Task 3 requires `restock(id, -10)` on stock 5 to throw, so #101 will most likely be green on its first run
(like #103).

Test helpers: `testing/ProductBuilder` (`aProduct().withSku(..).withStock(..).build()`, valid defaults,
a random default SKU, and `withId` for mocked repositories only) and `testing/Products` (object mother:
`keyboard()`, `soldOutMouse()`).

What is mocked: only the boundaries, `ProductRepository` and `PriceClient`. `ProductService`, `Product`,
`Money` and the `Clock` (`Clock.fixed`) are real.

### Strict stubs incident

`getReturnsExistingProduct` stubbed `prices.currentPrice("KB-01")` although `get` never calls the price
API. `MockitoExtension` uses strict stubs by default, so the test fails even though its assertions pass:

```
[ERROR] edu.itc.shop.service.ProductServiceTest.getReturnsExistingProduct -- Time elapsed: 0.113 s <<< ERROR!
org.mockito.exceptions.misusing.UnnecessaryStubbingException:

Unnecessary stubbings detected.
Clean & maintainable test code requires zero unnecessary code.
Following stubbings are unnecessary (click to navigate to relevant line of code):
  1. -> at edu.itc.shop.service.ProductServiceTest$Get.getReturnsExistingProduct(ProductServiceTest.java:97)
Please remove unnecessary stubbings or use 'lenient' strictness. More info: javadoc for UnnecessaryStubbingException class.
```

Fix: the stub is removed, not made `lenient()`. It was noise. Keeping it would suggest `get` depends on
the price API, and lenient stubbing would hide that kind of mistake in future tests.

Run: `./mvnw -q test -Dtest='ProductServiceTest,MoneyFormatterSpyTest'` (9 + 2 tests).

## Task 4: slice tests for web, JPA and security

Production code added in `src/main` (the starter classes were empty stubs):

- `ProductController`: `@RestController` at `/api/products` with `GET` (list/search via optional `q` parameter), `GET /{id}`, and `POST` (`@Valid CreateProduct`, returns `201 Created`).
- `ApiExceptionHandler`: `@RestControllerAdvice` extending `ResponseEntityExceptionHandler`, returning RFC 9457 `application/problem+json` for `MethodArgumentNotValidException` (400 with `errors: [{field, message}]`), `ProductNotFoundException` (404), `InsufficientStockException` (409), and `PriceUnavailableException` (503).
- `JwtClaims(String username, List<String> roles)` and `JwtException(String message)`.
- `JwtService`: verifies HS256 JWT tokens against `shop.security.jwt-secret`.
- `JwtFilter`: `OncePerRequestFilter` reading `Authorization: Bearer <token>`, populating `SecurityContextHolder` on valid claims, and returning `401` `application/problem+json` with `detail` on `JwtException`.
- `SecurityConfig`: stateless security chain (`SessionCreationPolicy.STATELESS`, `RequestAttributeSecurityContextRepository` with `requireExplicitSave(false)` so `MockMvc`'s `authenticated()` matcher sees the `JwtFilter` principal without creating HTTP sessions), CSRF disabled, `POST`/`DELETE /api/products/**` restricted to `ADMIN`, all other requests authenticated, and a `401` `WWW-Authenticate: Bearer` entry point. `JwtFilter` is wired via `ObjectProvider<JwtFilter>` / `ObjectProvider<JwtService>` so `@WebMvcTest` slices that import only `SecurityConfig` do not require a `JwtService` bean.

Slice tests added in `src/test`:

- `web/ProductControllerTest` (`@WebMvcTest(ProductController.class)` + `@Import(SecurityConfig.class)`, `MockMvcTester`, `@MockitoBean ProductService`): 5 tests covering 200 list, 404 `problem+json`, 400 validation error (`$.errors[0].field == "name"`, no service interaction), 403 for plain user, and 401 when unauthenticated.
- `repository/ProductRepositoryTest` (`@DataJpaTest`, `@ActiveProfiles("test")`, `TestEntityManager`): 3 tests covering `findByNameContainingIgnoreCase("KEYBOARD")` after `flush()`/`clear()`, `findBySku` present/empty, and `PersistenceException` on duplicate SKU via `persistAndFlush`.
- `repository/ProductQueryTest` (`@DataJpaTest`, `@ActiveProfiles("test")`, `@Sql("/fixtures/products.sql")`): 1 test asserting `countByPriceCentsLessThan(2000) == 2` against the 3-row SQL fixture.
- `security/JwtFilterTest` (`@WebMvcTest(ProductController.class)` + `@Import({SecurityConfig.class, JwtFilter.class})`, `MockMvc`, `@MockitoBean ProductService`, `@MockitoBean JwtService`): 3 tests covering missing header (`401`, no `jwt` call), valid `Bearer good` (`200`, `authenticated().withUsername("alice")`), and expired `Bearer old` (`401`, `$.detail == "expired"`).

Timing comparison vs Task 1 (Surefire run):

- Task 1 plain JUnit unit tests (11 tests, no Spring context): `MoneyTest` 0.249 s + `PricingServiceTest` 0.040 s = **0.289 s**.
- Task 4 Spring Boot slice tests (12 tests):
  - `ProductQueryTest` (`@DataJpaTest`, cold JPA/Hibernate/H2 startup): 5.463 s
  - `ProductRepositoryTest` (`@DataJpaTest`, reuses cached JPA context): 0.272 s
  - `JwtFilterTest` (`@WebMvcTest` + `SecurityConfig` + `JwtFilter`): 2.010 s
  - `ProductControllerTest` (`@WebMvcTest` + `SecurityConfig`): 0.611 s
  - Total slice tests: **8.356 s** (~29x slower than Task 1 due to Spring TestContext, Hibernate/H2, and MockMvc/Security filter chain startup; context caching keeps the second `@DataJpaTest` at 0.272 s).

Run: `./mvnw -q test`

## Task 5: integration tests, JaCoCo gate and CI

Additional production code merged in `src/main` for Task 5:

- `ProductController`: added `PATCH /api/products/{id}/stock?delta=` for restocking.
- `JwtService`: added HS256 `issue(username, roles[, ttl])` and support for both `shop.jwt.secret` and `shop.security.jwt-secret`.
- `SecurityConfig`: restricted `PATCH /api/products/**` to `ROLE_ADMIN` alongside `POST`/`DELETE`, and added a `403` `application/problem+json` access-denied handler.
- `ProductRepository.searchByPattern(String)`: native PostgreSQL `ILIKE` query for `ProductRepositoryPostgresIT`.
- `src/test/resources/application-test.yml`: H2 in-memory datasource, `create-drop`, test JWT secret, and placeholder price API base URL for `@ActiveProfiles("test")`.

Task 5 tests & build setup:

- `web/ProductApiIT` (`@SpringBootTest(RANDOM_PORT)` + `@AutoConfigureTestRestTemplate` + `@ActiveProfiles("test")` + `@MockitoBean PriceClient`): full-stack round trip (`POST` 201 + `Location` → `GET` 200), `GET /api/products/999` → 404 `ProblemDetail` (`"Product 999 not found"`), plus list, restock, 400/409/503 and 401/403 security flows. Runs under `maven-failsafe-plugin` during `verify`.
- `repository/ProductRepositoryPostgresIT` (`@DataJpaTest` + `@Testcontainers(disabledWithoutDocker = true)` + `@Container @ServiceConnection PostgreSQLContainer("postgres:17-alpine")`): runs `findByNameContainingIgnoreCase`, `searchByPattern` (`ILIKE`), and `ß` lookup on real PostgreSQL when Docker is running; cleanly skipped (not failed) when Docker is absent.
- `service/PriceClientTest` (`@RestClientTest(PriceClient.class)` + `MockRestServiceServer`): verifies `GET /prices/KB-01` → `Money.of("49.90")` with `server.verify()`, and maps 500/503 responses to `PriceUnavailableException`. Also verified locally that expecting a mismatched path fails `server.verify()`, then removed the intentionally failing test.
- `jacoco-maven-plugin:0.8.14`: `prepare-agent` (propagated via `@{argLine}` to both Surefire and Failsafe), `report` and `check` in `verify` enforcing ≥ 80 % bundle line coverage (excluding `ShopApplication` and `**/dto/*`).
- `.github/workflows/ci.yml`: runs `./mvnw -B --no-transfer-progress verify` on `ubuntu-latest` (JDK 25 Temurin, Maven cache, Docker available so `ProductRepositoryPostgresIT` executes on real Postgres) and uploads `surefire-reports`, `failsafe-reports`, and `target/site/jacoco` with `if: always()`.

### JaCoCo coverage report (`target/site/jacoco/index.html`)

Bundle line coverage across the 23 checked classes: **95.4 %** (267/280 lines covered; gate ≥ 80 % met).

Three least-covered classes (excluding `ShopApplication`, which is excluded from the gate at 50.0 %, 2/4 lines):

| Class | Line coverage | Covered / Total | Uncovered lines |
|---|---|---|---|
| `edu.itc.shop.security.JwtException` | 50.0 % | 2 / 4 | `(String, Throwable)` constructor |
| `edu.itc.shop.security.JwtService` | 83.0 % | 39 / 47 | short-secret constructor guard, `HmacSHA256` catch, malformed base64/payload catches |
| `edu.itc.shop.service.PriceClient` | 92.3 % | 12 / 13 | `price == null` empty-body guard |

Run: `./mvnw verify` (272 Surefire tests passed including Task 4 slice tests; Failsafe ran 4 `ProductApiIT` tests and skipped 2 `ProductRepositoryPostgresIT` tests locally without Docker; all 6 Failsafe tests run on GitHub Actions where Docker is available).

## Challenge

Production code added/fixed in `src/main`:

- `PriceClient`: `currentPrice(sku)` calls `GET {shop.price-api.base-url}/prices/{sku}` and returns
  `Money` from the `amount` and `currency` fields; a 5xx answer becomes `PriceUnavailableException`
  with the status code as message. It takes a `RestClient.Builder`, so Task 5's `@RestClientTest`
  with `MockRestServiceServer` can bind to it. Needs `spring-boot-starter-restclient` (added to pom.xml).
- `PriceUnavailableException(String message)`.
- `application.yml`: the key `shop.pricing.base-url` is renamed `shop.price-api.base-url`, the name the
  lab uses in `application-test.yml` and in the Task 5 test.
- `ProductService.search(String)`: trimmed the query (`query.trim()`) before calling
  `repo.findByNameContainingIgnoreCase`, fixing bug #102.
- `ProductPageController`: serves `GET /products/{sku}` (`text/html;charset=UTF-8`) rendering the product
  heading (`<h1>`), formatted price via `MoneyFormatter(Locale.GERMANY)` (`data-testid="product-price"`),
  `Add to cart` button, and client-side cart counter (`data-testid="cart-count"`).
- `SecurityConfig`: permitted public `GET /products/**` before the authenticated `/api/**` and `denyAll()` rules.
- `ShopApplication.seedDefaultCatalogue`: gated by `@ConditionalOnProperty(name = "shop.demo-seed", havingValue = "true")`
  (passed only by `spring-boot:run`), so it seeds `KB-01` for standalone runs without touching `@DataJpaTest` or Testcontainers tests.

Done:

- **Consumer contract** (`service/PriceClientPactTest`, Pact JVM 4.7.7): two interactions, a 200 with
  regex matchers on `amount` and `currency` (the only fields `PriceClient` reads), and a 503. Running it
  writes `target/pacts/shop-price-api.json`; the committed copy is `src/test/resources/pacts/shop-price-api.json`.
  Run: `./mvnw -q test -Dtest=PriceClientPactTest`.
- **Regression #101** (`regression/Bug101RestockBelowZeroTest`): green from the first run, because Task 3's
  `ProductService.restock` already rejects any result below zero (`newStock < 0`). Also covers the
  exact-zero boundary (`stock 5`, `delta -5` → `0`, saved), which kills PIT's `ConditionalsBoundary` mutant
  on `restock`.
- **Regression #102** (`regression/Bug102SearchTrailingSpaceTest`): written and committed in red first
  (`3a6bb71`, failing because `ProductService.search` did not trim trailing or leading spaces), then fixed
  in `ProductService.search` (`3340b4a`) so both tests turn green.
- **Regression #103** (`regression/Bug103DiscountRoundingTest`): green from the first run, because the
  team-written `PricingService.discounted` never had the starter's `HALF_EVEN` bug (it rounds through
  `Money`, `HALF_UP`). The second test (15 % off 0.50 = 0.43) is the case that fails with any `HALF_EVEN`
  rounding; 33 % off 10.00 is exactly 6.70 in both modes.
  Run all regression tests: `./mvnw -q test -Dtest='edu.itc.shop.regression.**'` (6 tests; the lab's
  `regression.*` matches nothing in Surefire 3.5).
- **End-to-end browser test** (`e2e/ProductPageE2E`, Playwright 1.51.0, `@Tag("e2e")`): starts the app on a
  random port (or targets `-Dshop.url=...` when provided), navigates to `/products/KB-01` in headless
  Chromium, asserts the `<h1>` heading and **Add to cart** button by ARIA role and `product-price`
  (`"49,90 €"`) / `cart-count` (`"0"` → `"1"`) by `data-testid` using auto-waiting `PlaywrightAssertions`.
  Excluded from default builds via the `exclude-e2e-by-default` Maven profile (`!groups`); `web/ProductPageControllerTest`
  keeps `edu.itc.shop.web` at 100 % JaCoCo coverage during `./mvnw verify`.
  Run: `./mvnw -q test -Dgroups=e2e` (or `-Dshop.url=http://localhost:8080`).
- **Mutation testing**: refreshed on the merged codebase — see `MUTATION.md` (72 % → 98 % → 100 %,
  63/63 mutations killed and 98 % line coverage across `edu.itc.shop.domain.*` and `edu.itc.shop.service.*`).

Final build summary (`./mvnw verify` + `./mvnw -q test -Dgroups=e2e`):
- Surefire default run: **278 tests** (unit, parameterized/repeated, Mockito, Pact, regression, and web/JPA/security/rest slices) — 0 failures.
- Failsafe (`*IT`): **6 tests** (4 `ProductApiIT` + 2 `ProductRepositoryPostgresIT`, skipped cleanly when Docker is offline).
- Playwright E2E (`-Dgroups=e2e`): **1 test** (`ProductPageE2E`) — 0 failures.
- JaCoCo bundle line coverage: **95.9 %** (307 / 320 lines across 24 checked classes; gate ≥ 80 % met).
