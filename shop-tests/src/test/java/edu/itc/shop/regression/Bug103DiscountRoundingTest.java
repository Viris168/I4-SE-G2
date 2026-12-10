package edu.itc.shop.regression;

import static org.assertj.core.api.Assertions.assertThat;

import edu.itc.shop.domain.Money;
import edu.itc.shop.domain.Percent;
import edu.itc.shop.service.PricingService;
import edu.itc.shop.service.TaxTable;
import org.junit.jupiter.api.Test;

class Bug103DiscountRoundingTest {

    private final PricingService pricing = new PricingService(TaxTable.defaults());

    /**
     * Bug #103: "A 33 % discount on 10.00 shows 6.69 in the cart but 6.70 on the invoice."
     * Cause in the course starter: PricingService.discounted rounded HALF_EVEN while Money rounds HALF_UP.
     */
    @Test
    void bug103_thirtyThreePercentOffTenIsSixSeventy() {
        assertThat(pricing.discounted(Money.of("10.00"), Percent.of(33))).isEqualTo(Money.of("6.70"));
    }

    /**
     * Bug #103, sharper case: 15 % off 0.50 is 0.425, where HALF_EVEN gives 0.42 and HALF_UP 0.43,
     * so this test fails for any HALF_EVEN rounding in the discount path.
     */
    @Test
    void bug103_discountRoundsHalfUpLikeMoney() {
        Money discounted = pricing.discounted(Money.of("0.50"), Percent.of(15));

        assertThat(discounted).isEqualTo(Money.of("0.43"));
        assertThat(discounted).isEqualTo(Money.of("0.425"));
    }
}
