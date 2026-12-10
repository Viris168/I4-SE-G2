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
- **Mutation testing**: refreshed after Task 3 and #101/#102 — see `MUTATION.md` (72 % → 98 % → 100 %,
  63/63 mutations killed across `edu.itc.shop.domain.*` and `edu.itc.shop.service.*`).

Run full suite: `./mvnw -q test` (261 tests, all passing).

Still waiting:

- The Playwright e2e test needs a product page (`/products/KB-01` with an Add to cart button) and a
  `SecurityConfig` that lets the page through (Task 4; `ProductController` and `SecurityConfig` are still
  empty stubs, while `ProductRepository.findBySku` is already in place from Task 3).
