package edu.itc.shop.service;

import edu.itc.shop.domain.Money;
import edu.itc.shop.domain.Percent;
import java.util.List;
import java.util.Objects;

/** Calculates VAT and gross prices from net amounts and a TaxTable. */
public class PricingService {

    private final TaxTable taxTable;

    public PricingService(TaxTable taxTable) {
        this.taxTable = Objects.requireNonNull(taxTable, "taxTable must not be null");
    }

    public Money gross(Money net, String country) {
        Objects.requireNonNull(net, "net must not be null");
        Percent rate = taxTable.rateFor(country);
        Money vat = vatAmount(net, rate);
        return net.plus(vat);
    }

    public List<PriceLine> breakdown(Money net, String country) {
        Objects.requireNonNull(net, "net must not be null");
        Percent rate = taxTable.rateFor(country);
        Money vat = vatAmount(net, rate);
        Money gross = net.plus(vat);
        String vatLabel = "VAT " + rate.value().stripTrailingZeros().toPlainString() + " %";
        return List.of(
                new PriceLine("net", net),
                new PriceLine(vatLabel, vat),
                new PriceLine("gross", gross)
        );
    }

    /** Applies a percentage discount to a net amount, rounding half-up to cents. */
    public Money discounted(Money net, Percent off) {
        Objects.requireNonNull(net, "net must not be null");
        return net.percentOff(off);
    }

    private Money vatAmount(Money net, Percent rate) {
        return new Money(net.amount().multiply(rate.asFraction()), net.currency());
    }
}
