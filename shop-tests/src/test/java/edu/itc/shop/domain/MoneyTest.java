package edu.itc.shop.domain;

import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("Money")
class MoneyTest {

    @Test
    @DisplayName("of() keeps two decimals")
    void ofKeepsScale() {
        Money m = Money.of("10.00");
        assertEquals(2, m.amount().scale());
        assertEquals(new BigDecimal("10.00"), m.amount());
    }

    @Test
    @DisplayName("plus() adds two amounts in the same currency")
    void plusAddsSameCurrency() {
        Money result = Money.of("10.00").plus(Money.of("2.50"));
        assertEquals(Money.of("12.50"), result);
    }

    @Test
    @DisplayName("times(3) multiplies amount")
    void timesMultipliesAmount() {
        Money result = Money.of("10.00").times(3);
        assertEquals(Money.of("30.00"), result);
    }

    @Test
    @DisplayName("negative amount is rejected")
    void negativeAmountIsRejected() {
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> Money.of("-1.00")
        );
        assertThat(ex.getMessage()).containsIgnoringCase("negative");
    }

    @Test
    @DisplayName("plus() rejects adding different currencies")
    void addingDifferentCurrenciesThrows() {
        Money eur = Money.of("10.00", "EUR");
        Money usd = Money.of("5.00", "USD");
        assertThrows(IllegalArgumentException.class, () -> eur.plus(usd));
    }

    @Nested
    @DisplayName("rounding")
    class Rounding {

        @Test
        @DisplayName("of(\"10.005\") rounds half-up to 10.01")
        void roundsHalfUp() {
            Money m = Money.of("10.005");
            assertEquals(new BigDecimal("10.01"), m.amount());
        }

        @Test
        @DisplayName("percentOff(15%) on 100.00 gives 85.00")
        void percentOffComputesDiscountedAmount() {
            Money discounted = Money.of("100.00").percentOff(Percent.of(15));
            assertEquals(Money.of("85.00"), discounted);
        }
    }
}
