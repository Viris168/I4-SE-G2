package edu.itc.shop.security;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/** Issues and verifies HS256 JWT tokens carrying username ({@code sub}), {@code roles} and {@code exp}. */
@Service
public class JwtService {

    private static final String HEADER_B64 = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
    private static final Duration DEFAULT_TTL = Duration.ofMinutes(15);

    private final byte[] secretBytes;
    private final ObjectMapper json;
    private final Clock clock;

    public JwtService(
            @Value("${shop.jwt.secret:${shop.security.jwt-secret}}") String secret,
            ObjectMapper json,
            Clock clock) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("JWT secret must be at least 32 bytes");
        }
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        this.json = json;
        this.clock = clock;
    }

    public String issue(String username, List<String> roles) {
        return issue(username, roles, DEFAULT_TTL);
    }

    public String issue(String username, List<String> roles, Duration ttl) {
        Instant now = clock.instant();
        Map<String, Object> payload = Map.of(
                "sub", username,
                "roles", roles,
                "iat", now.getEpochSecond(),
                "exp", now.plus(ttl).getEpochSecond());
        String payloadB64 = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(json.writeValueAsBytes(payload));
        String signingInput = HEADER_B64 + "." + payloadB64;
        String sigB64 = Base64.getUrlEncoder().withoutPadding().encodeToString(hmac(signingInput));
        return signingInput + "." + sigB64;
    }

    public JwtClaims parse(String token) {
        String[] parts = token == null ? new String[0] : token.split("\\.");
        if (parts.length != 3) {
            throw new JwtException("malformed token");
        }
        byte[] expectedSig = hmac(parts[0] + "." + parts[1]);
        byte[] actualSig = decodeUrl(parts[2]);
        if (!MessageDigest.isEqual(expectedSig, actualSig)) {
            throw new JwtException("invalid signature");
        }
        Map<String, Object> claims = readPayload(parts[1]);
        Number exp = (Number) claims.get("exp");
        if (exp == null || clock.instant().getEpochSecond() >= exp.longValue()) {
            throw new JwtException("expired");
        }
        String sub = (String) claims.get("sub");
        @SuppressWarnings("unchecked")
        List<String> roles = claims.get("roles") instanceof List<?> raw
                ? raw.stream().map(String::valueOf).toList()
                : List.of();
        return new JwtClaims(sub, roles);
    }

    private byte[] hmac(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secretBytes, "HmacSHA256"));
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 unavailable", e);
        }
    }

    private Map<String, Object> readPayload(String payloadB64) {
        try {
            return json.readValue(decodeUrl(payloadB64), new TypeReference<>() {});
        } catch (RuntimeException e) {
            throw new JwtException("malformed payload", e);
        }
    }

    private static byte[] decodeUrl(String value) {
        try {
            return Base64.getUrlDecoder().decode(value);
        } catch (IllegalArgumentException e) {
            throw new JwtException("invalid base64", e);
        }
    }
}
