package edu.itc.shop.service;

/** The external price API could not answer (it returned a 5xx status). */
public class PriceUnavailableException extends RuntimeException {

    public PriceUnavailableException(String message) {
        super(message);
    }
}
