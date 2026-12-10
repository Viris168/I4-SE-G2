package edu.itc.shop.security;

import java.util.List;

/** Claims extracted from a verified JWT. */
public record JwtClaims(String username, List<String> roles) {
}
