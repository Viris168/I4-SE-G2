package edu.itc.shop.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.EnumSource.Mode.EXCLUDE;

@DisplayName("OrderStatus")
class OrderStatusParamTest {

    @ParameterizedTest(name = "[{index}] {0} is not editable")
    @EnumSource(value = OrderStatus.class, names = {"PAID", "SHIPPED", "CANCELLED"})
    @DisplayName("closed statuses are not editable")
    void closedStatusesAreNotEditable(OrderStatus status) {
        assertFalse(status.isEditable());
    }

    @ParameterizedTest(name = "[{index}] {0} is editable")
    @EnumSource(value = OrderStatus.class, names = {"PAID", "SHIPPED", "CANCELLED"}, mode = EXCLUDE)
    @DisplayName("open statuses are editable")
    void openStatusesAreEditable(OrderStatus status) {
        assertTrue(status.isEditable());
    }
}
