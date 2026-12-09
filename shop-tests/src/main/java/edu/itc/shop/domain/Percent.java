package edu.itc.shop.domain;

import java.math.BigDecimal;
import java.util.Objects;

/** Percentage value between 0 and 100 inclusive. */
public record Percent(BigDecimal value) {

    public Percent {
        Objects.requireNonNull(value, "value must not be null");
        if (value.signum() < 0 || value.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Percent must be between 0 and 100: " + value);
        }
    }

    public static Percent of(int value) {
        return new Percent(BigDecimal.valueOf(value));
    }

    public static Percent of(BigDecimal value) {
        return new Percent(value);
    }

    public static Percent of(String value) {
        Objects.requireNonNull(value, "value must not be null");
        return new Percent(new BigDecimal(value));
    }

    /** Returns this percentage as a decimal fraction (e.g., 15 -> 0.15). */
    public BigDecimal asFraction() {
        return value.movePointLeft(2);
    }
}
