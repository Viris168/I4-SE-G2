package edu.itc.shop.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Product")
class ProductParamTest {

    @ParameterizedTest(name = "[{index}] sku = \"{0}\"")
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    @DisplayName("a blank SKU is rejected")
    void blankSkuIsRejected(String sku) {
        assertThatThrownBy(() -> new Product(sku, "Name", 100))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("SKU");
    }
}
