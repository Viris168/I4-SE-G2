package edu.itc.shop.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import edu.itc.shop.domain.Money;
import java.util.Locale;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

/** A spy wraps the real MoneyFormatter: real behavior unless one call is stubbed with doReturn. */
@ExtendWith(MockitoExtension.class)
@DisplayName("MoneyFormatter spy")
class MoneyFormatterSpyTest {

    @Spy MoneyFormatter formatter = new MoneyFormatter(Locale.GERMANY);

    @Test
    @DisplayName("the real method formats 49.90 EUR as '49,90 €'")
    void realCallFormatsGermanStyle() {
        assertThat(formatter.format(Money.of("49.90"))).isEqualTo("49,90 €");
        verify(formatter).format(Money.of("49.90"));
    }

    @Test
    @DisplayName("doReturn stubs only ZERO; other amounts still use the real method")
    void doReturnStubsOneArgumentOnly() {
        doReturn("n/a").when(formatter).format(Money.ZERO);

        assertThat(formatter.format(Money.ZERO)).isEqualTo("n/a");
        assertThat(formatter.format(Money.ZERO)).isEqualTo("n/a");
        assertThat(formatter.format(Money.of("49.90"))).isEqualTo("49,90 €");
        verify(formatter, times(2)).format(Money.ZERO);
    }
}
