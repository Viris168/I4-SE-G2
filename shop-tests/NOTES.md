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

## Challenge (partial: the parts that do not need Tasks 3 to 5)

Production code added in `src/main`:

- `PriceClient`: `currentPrice(sku)` calls `GET {shop.price-api.base-url}/prices/{sku}` and returns
  `Money` from the `amount` and `currency` fields; a 5xx answer becomes `PriceUnavailableException`
  with the status code as message. It takes a `RestClient.Builder`, so Task 5's `@RestClientTest`
  with `MockRestServiceServer` can bind to it. Needs `spring-boot-starter-restclient` (added to pom.xml).
- `PriceUnavailableException(String message)`.
- `application.yml`: the key `shop.pricing.base-url` is renamed `shop.price-api.base-url`, the name the
  lab uses in `application-test.yml` and in the Task 5 test.

Done:

- **Consumer contract** (`service/PriceClientPactTest`, Pact JVM 4.7.7): two interactions, a 200 with
  regex matchers on `amount` and `currency` (the only fields `PriceClient` reads), and a 503. Running it
  writes `target/pacts/shop-price-api.json`; the committed copy is `src/test/resources/pacts/shop-price-api.json`.
  Run: `./mvnw -q test -Dtest=PriceClientPactTest`.
- **Regression #103** (`regression/Bug103DiscountRoundingTest`): green from the first run, because the
  team-written `PricingService.discounted` never had the starter's `HALF_EVEN` bug (it rounds through
  `Money`, `HALF_UP`). The second test (15 % off 0.50 = 0.43) is the case that fails with any `HALF_EVEN`
  rounding; 33 % off 10.00 is exactly 6.70 in both modes.
  Run: `./mvnw -q test -Dtest='edu.itc.shop.regression.**'` (the lab's `regression.*` matches nothing in Surefire 3.5).
- **Mutation testing**: see `MUTATION.md` (72 % → 98 %, for the classes that exist so far).

Still waiting:

- Regression #101 and #102 need `ProductService.restock` and `search` (Task 3).
- The Playwright e2e test needs a product page (`/products/KB-01` with an Add to cart button),
  `ProductRepository.findBySku` and a `SecurityConfig` that lets the page through (Task 4).
- `MUTATION.md` must be refreshed once `ProductService` and its tests exist.

## Task 5: integration tests, JaCoCo gate and CI

Production code added in `src/main` (the web and security starter classes were still 4-line stubs on `lab-06`, and `ProductRepository` lacked the PostgreSQL `ILIKE` query):

- `ProductController` (`/api/products`: `GET` list with optional `q`, `GET /{id}`, `POST` returning `201 Created` + `Location`, `PATCH /{id}/stock?delta=`).
- `ApiExceptionHandler` (`@RestControllerAdvice` mapping `ProductNotFoundException` → 404, `InsufficientStockException` → 409, `PriceUnavailableException` → 503, and validation errors → 400 with `errors` list, all as `application/problem+json`).
- `JwtClaims`, `JwtException`, `JwtService` (HS256 issue/parse with `exp` check, reading `shop.jwt.secret` or `shop.security.jwt-secret`), `JwtFilter` (`OncePerRequestFilter` setting authentication or answering 401 `problem+json` on `JwtException`), and `SecurityConfig` (stateless JWT chain; `POST`/`PATCH` require `ROLE_ADMIN`, all `/api/**` require authentication, `anyRequest().denyAll()`).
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

Run: `./mvnw verify` (260 Surefire tests passed; Failsafe ran 4 `ProductApiIT` tests and skipped 2 `ProductRepositoryPostgresIT` tests locally without Docker; all 6 Failsafe tests run on GitHub Actions where Docker is available).
