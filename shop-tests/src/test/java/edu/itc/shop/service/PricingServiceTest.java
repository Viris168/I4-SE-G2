package edu.itc.shop.service;

import edu.itc.shop.domain.Money;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("PricingService")
class PricingServiceTest {

    private static TaxTable taxTable;
    private PricingService service;

    @BeforeAll
    static void loadTaxTable() {
        taxTable = TaxTable.defaults();
    }

    @BeforeEach
    void setUp() {
        service = new PricingService(taxTable);
    }

    @AfterEach
    void tearDown() {
        service = null;
    }

    @Test
    @DisplayName("gross() for DE computes 19% VAT and 3-line breakdown")
    void grossForGermany() {
        Money net = Money.of("10.00");
        Money gross = service.gross(net, "DE");

        assertAll("gross",
                () -> assertEquals(new BigDecimal("11.90"), gross.amount()),
                () -> assertEquals("EUR", gross.currency()),
                () -> assertEquals(3, service.breakdown(net, "DE").size())
        );
    }

    @Test
    @DisplayName("breakdown() for FR returns net, VAT 20 %, and gross lines")
    void breakdownForFrance() {
        List<PriceLine> lines = service.breakdown(Money.of("100.00"), "FR");

        assertThat(lines)
                .extracting(PriceLine::label, PriceLine::amount)
                .containsExactly(
                        tuple("net", Money.of("100.00")),
                        tuple("VAT 20 %", Money.of("20.00")),
                        tuple("gross", Money.of("120.00"))
                );
    }

    @Nested
    @DisplayName("when country is unknown")
    class WhenCountryIsUnknown {

        @Test
        @DisplayName("gross() throws for unknown country XX")
        void grossThrowsForUnknownCountry() {
            IllegalArgumentException ex = assertThrows(
                    IllegalArgumentException.class,
                    () -> service.gross(Money.of("10.00"), "XX")
            );
            assertThat(ex.getMessage()).contains("XX");
        }

        @Test
        @DisplayName("breakdown() throws for unknown country XX")
        void breakdownThrowsForUnknownCountry() {
            IllegalArgumentException ex = assertThrows(
                    IllegalArgumentException.class,
                    () -> service.breakdown(Money.of("10.00"), "XX")
            );
            assertThat(ex.getMessage()).contains("XX");
        }
    }
}
