package edu.itc.shop.service;

import edu.itc.shop.domain.Money;
import edu.itc.shop.domain.Percent;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

@DisplayName("Pricing rules")
class PricingRulesParamTest {

    static final TaxTable taxes = TaxTable.defaults();
    final PricingService pricing = new PricingService(taxes);

    @ParameterizedTest(name = "[{index}] {0} → {1} %")
    @CsvSource({
            "DE, 19",
            "FR, 20",
            "IE, 23",
            "'', 0"
    })
    @DisplayName("VAT rate per country")
    void vatRatePerCountry(String country, int expectedRate) {
        assertEquals(Percent.of(expectedRate), taxes.rateFor(country));
    }

    @ParameterizedTest(name = "[{index}] {0} in \"{1}\" → {2}")
    @CsvFileSource(resources = "/fixtures/tax-rates.csv", numLinesToSkip = 1)
    @DisplayName("gross price from fixtures/tax-rates.csv")
    void grossFromCsvFile(String net, String country, String expectedGross) {
        assertEquals(Money.of(expectedGross), pricing.gross(Money.of(net), country));
    }

    @ParameterizedTest
    @MethodSource("discountCases")
    @DisplayName("discount is applied")
    void discountIsApplied(Money net, Percent off, Money expected) {
        assertEquals(expected, pricing.discounted(net, off));
    }

    static Stream<Arguments> discountCases() {
        return Stream.of(
                argumentSet("0 % leaves 100.00 unchanged",
                        Money.of("100.00"), Percent.of(0), Money.of("100.00")),
                argumentSet("15 % on 100.00 gives 85.00",
                        Money.of("100.00"), Percent.of(15), Money.of("85.00")),
                argumentSet("50 % on 0.01 stays 0.01 (floor, half-up)",
                        Money.of("0.01"), Percent.of(50), Money.of("0.01")),
                argumentSet("100 % gives 0.00",
                        Money.of("100.00"), Percent.of(100), Money.of("0.00")),
                argumentSet("33 % on 10.00 gives 6.70 (half-up)",
                        Money.of("10.00"), Percent.of(33), Money.of("6.70"))
        );
    }
}
