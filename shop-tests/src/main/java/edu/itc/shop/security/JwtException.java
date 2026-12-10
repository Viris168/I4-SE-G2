package edu.itc.shop.security;

/** Raised when a bearer token is malformed, expired or fails signature verification. */
public class JwtException extends RuntimeException {

    public JwtException(String message) {
        super(message);
    }

    public JwtException(String message, Throwable cause) {
        super(message, cause);
    }
}
