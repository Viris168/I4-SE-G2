package edu.itc.shop.util;

import edu.itc.shop.domain.Money;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Currency;
import java.util.Locale;
import java.util.Objects;

/**
 * Formats money for display in a locale: amount with two decimals, a plain space, then the
 * currency symbol, e.g. {@code "49,90 €"} for {@link Locale#GERMANY}.
 */
public class MoneyFormatter {

    private final Locale locale;

    public MoneyFormatter(Locale locale) {
        this.locale = Objects.requireNonNull(locale, "locale must not be null");
    }

    public String format(Money money) {
        Objects.requireNonNull(money, "money must not be null");
        NumberFormat number = NumberFormat.getNumberInstance(locale);
        number.setMinimumFractionDigits(2);
        number.setMaximumFractionDigits(2);
        number.setRoundingMode(RoundingMode.HALF_UP);
        String symbol = Currency.getInstance(money.currency()).getSymbol(locale);
        return number.format(money.amount()) + " " + symbol;
    }
}
