package edu.itc.shop.security;

import java.util.List;

/** Verified claims extracted from a bearer JWT. */
public record JwtClaims(String username, List<String> roles) {
}
