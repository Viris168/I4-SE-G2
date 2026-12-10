package edu.itc.shop.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Money and Percent factories and boundaries (added for mutation testing)")
class MoneyAndPercentFactoryTest {

    @Test
    @DisplayName("times(0) gives zero instead of throwing")
    void timesZeroGivesZero() {
        assertThat(Money.of("10.00").times(0)).isEqualTo(Money.of("0.00"));
    }

    @Test
    @DisplayName("times(-1) is rejected")
    void timesNegativeIsRejected() {
        assertThatThrownBy(() -> Money.of("10.00").times(-1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("negative");
    }

    @Test
    @DisplayName("of(BigDecimal, currency) scales the amount to two decimals")
    void ofBigDecimalScales() {
        Money money = Money.of(new BigDecimal("7.5"), "USD");

        assertThat(money.amount()).isEqualByComparingTo("7.50");
        assertThat(money.amount().scale()).isEqualTo(2);
        assertThat(money.currency()).isEqualTo("USD");
    }

    @Test
    @DisplayName("Percent.of(BigDecimal) and Percent.of(String) keep the value")
    void percentFactoriesKeepTheValue() {
        assertThat(Percent.of(new BigDecimal("12.5")).value()).isEqualByComparingTo("12.5");
        assertThat(Percent.of("7").asFraction()).isEqualByComparingTo("0.07");
    }

    @Test
    @DisplayName("0 % and 100 % are allowed, -1 % and 101 % are not")
    void percentBoundaries() {
        assertThat(Percent.of(0).value()).isEqualByComparingTo("0");
        assertThat(Percent.of(100).value()).isEqualByComparingTo("100");
        assertThatThrownBy(() -> Percent.of(-1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Percent.of(101)).isInstanceOf(IllegalArgumentException.class);
    }
}
