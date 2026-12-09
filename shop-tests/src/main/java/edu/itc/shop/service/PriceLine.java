package edu.itc.shop.service;

import edu.itc.shop.domain.Money;
import java.util.Objects;

/** Single line in a price breakdown. */
public record PriceLine(String label, Money amount) {

    public PriceLine {
        Objects.requireNonNull(label, "label must not be null");
        Objects.requireNonNull(amount, "amount must not be null");
    }
}
