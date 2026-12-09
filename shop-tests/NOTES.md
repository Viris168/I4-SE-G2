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
