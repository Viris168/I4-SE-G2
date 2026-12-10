package edu.itc.shop.service;

/** A stock change would leave the stock below zero. */
public class InsufficientStockException extends RuntimeException {

    public InsufficientStockException(String sku, int stock, int delta) {
        super("Cannot change stock of " + sku + " by " + delta + ": only " + stock + " in stock");
    }
}
