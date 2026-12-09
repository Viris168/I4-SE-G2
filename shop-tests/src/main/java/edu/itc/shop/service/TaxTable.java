package edu.itc.shop.service;

import edu.itc.shop.domain.Percent;
import java.util.Map;
import java.util.Objects;

/** Lookup table mapping country codes to VAT rates. */
public class TaxTable {

    private final Map<String, Percent> rates;

    public TaxTable(Map<String, Percent> rates) {
        Objects.requireNonNull(rates, "rates must not be null");
        this.rates = Map.copyOf(rates);
    }

    public static TaxTable defaults() {
        return new TaxTable(Map.of(
                "DE", Percent.of(19),
                "FR", Percent.of(20)
        ));
    }

    public Percent rateFor(String country) {
        if (country == null || !rates.containsKey(country)) {
            throw new IllegalArgumentException("Unknown country: " + country);
        }
        return rates.get(country);
    }
}
