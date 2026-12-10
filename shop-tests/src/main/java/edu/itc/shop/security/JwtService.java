package edu.itc.shop.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** Issues and verifies HS256 JWT tokens for stateless API authentication. */
@Service
public class JwtService {

    private static final String HMAC_SHA256 = "HmacSHA256";
    private static final Base64.Decoder URL_DECODER = Base64.getUrlDecoder();

    private final byte[] secretBytes;
    private final JsonMapper json = new JsonMapper();

    public JwtService(
            @Value("${shop.security.jwt-secret:dev-only-secret-change-in-production-0123456789}") String secret) {
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
    }

    public JwtClaims parse(String token) {
        if (token == null || token.isBlank()) {
            throw new JwtException("missing token");
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw new JwtException("malformed token");
        }
        String signingInput = parts[0] + "." + parts[1];
        byte[] expectedSig = sign(signingInput);
        byte[] actualSig;
        try {
            actualSig = URL_DECODER.decode(parts[2]);
        } catch (IllegalArgumentException ex) {
            throw new JwtException("malformed token", ex);
        }
        if (!MessageDigest.isEqual(expectedSig, actualSig)) {
            throw new JwtException("invalid signature");
        }

        Map<String, Object> payload;
        try {
            byte[] payloadBytes = URL_DECODER.decode(parts[1]);
            payload = json.readValue(payloadBytes, new TypeReference<>() {});
        } catch (Exception ex) {
            throw new JwtException("malformed payload", ex);
        }

        Object expObj = payload.get("exp");
        if (expObj instanceof Number expNum && Instant.now().getEpochSecond() >= expNum.longValue()) {
            throw new JwtException("expired");
        }

        String sub = payload.get("sub") instanceof String s ? s : null;
        if (sub == null || sub.isBlank()) {
            throw new JwtException("missing subject");
        }
        List<String> roles = payload.get("roles") instanceof List<?> rawRoles
                ? rawRoles.stream().map(String::valueOf).toList()
                : List.of();
        return new JwtClaims(sub, roles);
    }

    private byte[] sign(String input) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            mac.init(new SecretKeySpec(secretBytes, HMAC_SHA256));
            return mac.doFinal(input.getBytes(StandardCharsets.UTF_8));
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to verify JWT signature", ex);
        }
    }
}
