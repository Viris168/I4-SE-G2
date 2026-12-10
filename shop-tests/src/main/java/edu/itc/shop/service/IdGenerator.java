package edu.itc.shop.service;

import java.security.SecureRandom;

/** Generates order ids of the form "ORD-" followed by 8 upper-case base-36 characters. */
public class IdGenerator {

    private static final String ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final int LENGTH = 8;

    private final SecureRandom random = new SecureRandom();

    public String nextOrderId() {
        StringBuilder id = new StringBuilder("ORD-");
        for (int i = 0; i < LENGTH; i++) {
            id.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return id.toString();
    }
}
