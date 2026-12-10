# Mutation testing (challenge)

Tool: PIT 1.30.2 with pitest-junit5-plugin 1.2.3 (runs on JUnit Platform 6), default mutators,
target classes `edu.itc.shop.domain.*` and `edu.itc.shop.service.*`.

```
./mvnw test-compile org.pitest:pitest-maven:mutationCoverage
# report: target/pit-reports/index.html
```

**Scope of this run.** It covers the production code that exists after Tasks 1 and 2 plus
`PriceClient`: `Money`, `Percent`, `Product`, `OrderStatus`, `PricingService`, `TaxTable`,
`PriceLine`, `IdGenerator`, `PriceClient`. `ProductService` and `MoneyFormatter` are still empty
stubs, so this file must be refreshed once Tasks 3 to 5 are merged.

## Score

| | Before | After |
|---|---|---|
| Mutations generated | 46 | 46 |
| Killed | 33 (72 %) | 45 (98 %) |
| No coverage | 12 | 0 |
| Survived | 1 | 1 (equivalent) |
| Line coverage of mutated classes | 78 % (83/106) | 96 % (102/106) |
| Test strength | 97 % | 98 % |

## Survivors and what was done

| # | Class | Line | Mutator | Why it survived | Change |
|---|---|---|---|---|---|
| 1 | `Money` | 47 | ConditionalsBoundary: `factor < 0` → `factor <= 0` | No test called `times(0)`, so the boundary was never checked. | `MoneyAndPercentFactoryTest.timesZeroGivesZero` expects `0.00`. Killed. |
| 2 | `Money` | 35 | NullReturnVals in `of(BigDecimal, String)` | Untested factory: no test used this overload. | `ofBigDecimalScales` checks amount, scale and currency. Killed. |
| 3 | `Percent` | 21 | NullReturnVals in `of(BigDecimal)` | Untested factory. | `percentFactoriesKeepTheValue`. Killed. |
| 4 | `Percent` | 26 | NullReturnVals in `of(String)` | Untested factory. | `percentFactoriesKeepTheValue` (via `asFraction()`). Killed. |
| 5 | `Product` | 35 | NegateConditionals on `name == null` / `name.isBlank()` (2 mutants) | No test for the name rule; no test built a valid product. | `ProductTest.blankNameIsRejected` and `newProductKeepsItsValues`. Killed. |
| 6 | `Product` | 38 | ConditionalsBoundary and NegateConditionals on `priceCents < 0` (2 mutants) | No test for the price rule or its boundary. | `negativePriceIsRejected` and `zeroPriceIsAllowed`. Killed. |
| 7 | `Product` | 47, 51, 55, 59 | Return-value mutants on `id()`, `sku()`, `name()`, `priceCents()` (4 mutants) | No test read the getters. | `newProductKeepsItsValues` asserts each getter, and that `id()` is null before saving. Killed. |
| 8 | `Product` | 63 | PrimitiveReturns: `stock()` → `0` | **Equivalent for now:** nothing in `Product` sets `stock`, so it is always 0 and the mutant behaves the same. | None. Revisit when a restock method is added (Task 3 / bug #101). |

Observation: before the change, `Product` showed "no coverage" for the SKU check although
`ProductParamTest.blankSkuIsRejected` exercises it in the normal build. PIT did not attribute that
test's coverage to `Product` (its invocation names contain tab and quote characters). The new
`ProductTest` covers the constructor with plain names.
