package edu.itc.shop.domain;

/** Lifecycle of an order. Only a NEW order can still be edited. */
public enum OrderStatus {
    NEW,
    PAID,
    SHIPPED,
    CANCELLED;

    public boolean isEditable() {
        return this == NEW;
    }
}
