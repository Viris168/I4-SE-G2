package edu.itc.shop.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/** Immutable monetary value with currency and 2-decimal HALF_UP scale. */
public record Money(BigDecimal amount, String currency) {

    private static final String DEFAULT_CURRENCY = "EUR";
    private static final int SCALE = 2;

    /** 0.00 EUR. */
    public static final Money ZERO = new Money(BigDecimal.ZERO, DEFAULT_CURRENCY);

    public Money {
        Objects.requireNonNull(amount, "amount must not be null");
        Objects.requireNonNull(currency, "currency must not be null");
        if (currency.isBlank()) {
            throw new IllegalArgumentException("currency must not be blank");
        }
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("Amount must not be negative: " + amount);
        }
        amount = amount.setScale(SCALE, RoundingMode.HALF_UP);
    }

    public static Money of(String amount) {
        return of(amount, DEFAULT_CURRENCY);
    }

    public static Money of(String amount, String currency) {
        Objects.requireNonNull(amount, "amount must not be null");
        return new Money(new BigDecimal(amount), currency);
    }

    public static Money of(BigDecimal amount, String currency) {
        return new Money(amount, currency);
    }

    public Money plus(Money other) {
        Objects.requireNonNull(other, "other must not be null");
        if (!currency.equals(other.currency)) {
            throw new IllegalArgumentException("Cannot add different currencies: " + currency + " vs " + other.currency);
        }
        return new Money(amount.add(other.amount), currency);
    }

    public Money times(int factor) {
        if (factor < 0) {
            throw new IllegalArgumentException("Factor must not be negative: " + factor);
        }
        return new Money(amount.multiply(BigDecimal.valueOf(factor)), currency);
    }

    public Money percentOff(Percent percent) {
        Objects.requireNonNull(percent, "percent must not be null");
        BigDecimal multiplier = BigDecimal.ONE.subtract(percent.asFraction());
        return new Money(amount.multiply(multiplier), currency);
    }
}
