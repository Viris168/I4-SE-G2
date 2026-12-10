package edu.itc.shop.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("Product (added for mutation testing)")
class ProductTest {

    @Test
    @DisplayName("a new product keeps its values, has no id yet and no stock")
    void newProductKeepsItsValues() {
        Product product = new Product("KB-01", "Mechanical Keyboard", 4990);

        assertThat(product.sku()).isEqualTo("KB-01");
        assertThat(product.name()).isEqualTo("Mechanical Keyboard");
        assertThat(product.priceCents()).isEqualTo(4990);
        assertThat(product.id()).isNull();
        assertThat(product.stock()).isZero();
    }

    @ParameterizedTest(name = "[{index}] blank name")
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    @DisplayName("a blank name is rejected")
    void blankNameIsRejected(String name) {
        assertThatThrownBy(() -> new Product("KB-01", name, 4990))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Name");
    }

    @Test
    @DisplayName("a negative price is rejected")
    void negativePriceIsRejected() {
        assertThatThrownBy(() -> new Product("KB-01", "Keyboard", -1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("-1");
    }

    @Test
    @DisplayName("a price of zero is allowed")
    void zeroPriceIsAllowed() {
        assertThat(new Product("FREE-01", "Sticker", 0).priceCents()).isZero();
    }
}
