# Mutation testing (challenge)

Tool: PIT 1.30.2 with pitest-junit5-plugin 1.2.3 (runs on JUnit Platform 6), default mutators,
target classes `edu.itc.shop.domain.*` and `edu.itc.shop.service.*`.

```
./mvnw test-compile org.pitest:pitest-maven:mutationCoverage
# report: target/pit-reports/index.html
```

**Scope of this run.** Covers all implemented classes under `edu.itc.shop.domain.*` and
`edu.itc.shop.service.*` after Tasks 1 to 3 plus `PriceClient`: `Money`, `Percent`, `Product`
(including the 4-argument constructor, `createdAt`, and `changeStock`), `OrderStatus`,
`PricingService`, `TaxTable`, `IdGenerator`, `PriceClient`, and `ProductService` (9 mutated
classes; `PriceLine` and the exception classes generate no mutations).

## Score

| | Pass 1 (before) | Pass 1 (after) | Pass 2 (with Task 3 & #101/#102) |
|---|---|---|---|
| Mutations generated | 46 | 46 | 63 |
| Killed | 33 (72 %) | 45 (98 %) | 63 (100 %) |
| No coverage | 12 | 0 | 0 |
| Survived | 1 | 1 (equivalent) | 0 |
| Line coverage of mutated classes | 78 % (83/106) | 96 % (102/106) | 96 % (134/139) |
| Test strength | 97 % | 98 % | 100 % |

## Pass 1 survivors and what was done

| # | Class | Line | Mutator | Why it survived | Change |
|---|---|---|---|---|---|
| 1 | `Money` | 47 | ConditionalsBoundary: `factor < 0` → `factor <= 0` | No test called `times(0)`, so the boundary was never checked. | `MoneyAndPercentFactoryTest.timesZeroGivesZero` expects `0.00`. Killed. |
| 2 | `Money` | 35 | NullReturnVals in `of(BigDecimal, String)` | Untested factory: no test used this overload. | `ofBigDecimalScales` checks amount, scale and currency. Killed. |
| 3 | `Percent` | 21 | NullReturnVals in `of(BigDecimal)` | Untested factory. | `percentFactoriesKeepTheValue`. Killed. |
| 4 | `Percent` | 26 | NullReturnVals in `of(String)` | Untested factory. | `percentFactoriesKeepTheValue` (via `asFraction()`). Killed. |
| 5 | `Product` | 35 | NegateConditionals on `name == null` / `name.isBlank()` (2 mutants) | No test for the name rule; no test built a valid product. | `ProductTest.blankNameIsRejected` and `newProductKeepsItsValues`. Killed. |
| 6 | `Product` | 38 | ConditionalsBoundary and NegateConditionals on `priceCents < 0` (2 mutants) | No test for the price rule or its boundary. | `negativePriceIsRejected` and `zeroPriceIsAllowed`. Killed. |
| 7 | `Product` | 47, 51, 55, 59 | Return-value mutants on `id()`, `sku()`, `name()`, `priceCents()` (4 mutants) | No test read the getters. | `newProductKeepsItsValues` asserts each getter, and that `id()` is null before saving. Killed. |
| 8 | `Product` | 74 (was 63) | PrimitiveReturns: `stock()` → `0` | Was equivalent in Pass 1 because nothing in `Product` could set `stock`. | **Killed in Pass 2** once Task 3 added the 4-arg constructor and `changeStock(int)` and the service/regression tests checked non-zero stock. |

## Pass 2 refresh (after Task 3 and regression tests #101 / #102)

- Package breakdown: `edu.itc.shop.domain` — 4 classes, 36/36 killed (100 %), 66/70 lines covered (94 %);
  `edu.itc.shop.service` — 5 classes, 27/27 killed (100 %), 68/69 lines covered (99 %).
- `ProductService` introduced 14 mutations and all 14 are killed. Notably, the `ConditionalsBoundary`
  mutant on `ProductService.restock` line 62 (`newStock < 0` → `newStock <= 0`) is killed specifically by
  `Bug101RestockBelowZeroTest.bug101_restockDownToExactlyZeroIsAllowed`; `ProductServiceTest` alone only
  exercised `+3` and `-10`, so without the boundary regression test that mutant would have survived.
- `Product` grew by 3 mutations (line 51 stock validation and line 78 `createdAt()`), all killed, and
  former survivor #8 (`stock()` → `0`) is now killed as well.
- The 5 uncovered lines (134/139) are JPA's `protected Product()` constructor (2 lines), the throw
  statement inside `Product`'s 4-arg negative-stock guard (its condition mutants are still killed via
  valid/zero stock calls), `Money`'s blank-currency guard, and `PriceClient`'s empty-body guard.

Observation: in Pass 1, `Product` initially showed "no coverage" for the SKU check although
`ProductParamTest.blankSkuIsRejected` exercises it in the normal build. PIT did not attribute that
test's coverage to `Product` (its invocation names contain tab and quote characters). `ProductTest`
covers the constructor with plain names.
