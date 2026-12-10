package edu.itc.shop.security;

/** Thrown when a JWT cannot be parsed, fails signature verification, or is expired. */
public class JwtException extends RuntimeException {

    public JwtException(String message) {
        super(message);
    }

    public JwtException(String message, Throwable cause) {
        super(message, cause);
    }
}
