package com.demo.upimesh.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.regex.Pattern;

/** Verifies individually revocable HMAC credentials and one-time request nonces. */
@Service
public class BridgeCredentialVerifier {
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9_-]{1,64}");
    private static final Pattern NONCE = Pattern.compile("[A-Za-z0-9_-]{16,128}");
    private static final Pattern SIGNATURE = Pattern.compile("[A-Za-z0-9_-]{43}");
    private static final long TIMESTAMP_SKEW_SECONDS = 60;
    private static final Duration NONCE_TTL = Duration.ofMinutes(2);
    private static final String METHOD = "POST";
    private static final String PATH = "/api/bridge/ingest";

    private final Map<String, byte[]> credentials;
    private final StringRedisTemplate redis;

    public BridgeCredentialVerifier(
            @Value("${upi.security.bridge-credentials:}") String configuredCredentials,
            StringRedisTemplate redis) {
        this.credentials = parseCredentials(configuredCredentials);
        this.redis = redis;
    }

    /**
     * The signature covers method, path, bridge ID, timestamp, nonce, hop count,
     * and the exact UTF-8 request bytes. Redis is required to prevent nonce replay.
     */
    public boolean verify(
            String bridgeId,
            String timestampText,
            String nonce,
            String signature,
            int hopCount,
            String requestBody) {
        if (credentials.isEmpty()) {
            throw new AuthenticationNotConfiguredException();
        }
        if (bridgeId == null || !ID.matcher(bridgeId).matches()
                || timestampText == null || nonce == null || !NONCE.matcher(nonce).matches()
                || signature == null || !SIGNATURE.matcher(signature).matches() || requestBody == null) {
            return false;
        }
        byte[] secret = credentials.get(bridgeId);
        if (secret == null) {
            return false;
        }

        long timestamp;
        try {
            timestamp = Long.parseLong(timestampText);
        } catch (NumberFormatException ex) {
            return false;
        }
        long now = Instant.now().getEpochSecond();
        if (timestamp < now - TIMESTAMP_SKEW_SECONDS || timestamp > now + TIMESTAMP_SKEW_SECONDS) {
            return false;
        }
        if (hopCount < 0 || hopCount > 5) {
            return false;
        }

        String bodyHash = sha256Hex(requestBody.getBytes(StandardCharsets.UTF_8));
        String canonical = String.join("\n", METHOD, PATH, bridgeId, timestampText,
                nonce, Integer.toString(hopCount), bodyHash);
        String expected = sign(secret, canonical);
        if (!MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.US_ASCII),
                signature.getBytes(StandardCharsets.US_ASCII))) {
            return false;
        }

        try {
            Boolean accepted = redis.opsForValue().setIfAbsent(
                    "upi:bridge:nonce:" + bridgeId + ":" + nonce, "1", NONCE_TTL);
            if (accepted == null) {
                throw new ReplayStoreUnavailableException();
            }
            return accepted;
        } catch (DataAccessException ex) {
            throw new ReplayStoreUnavailableException(ex);
        }
    }

    private static Map<String, byte[]> parseCredentials(String raw) {
        Map<String, byte[]> result = new HashMap<>();
        if (raw == null || raw.isBlank()) {
            return Map.of();
        }
        for (String entry : raw.split(",")) {
            String[] parts = entry.trim().split("=", 2);
            if (parts.length != 2 || !ID.matcher(parts[0]).matches()) {
                throw new IllegalArgumentException("Invalid bridge credential configuration");
            }
            byte[] secret;
            try {
                secret = Base64.getUrlDecoder().decode(parts[1]);
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("Bridge secrets must be URL-safe Base64", ex);
            }
            if (secret.length < 32 || result.putIfAbsent(parts[0], secret) != null) {
                throw new IllegalArgumentException(
                        "Bridge IDs must be unique and secrets at least 32 bytes");
            }
        }
        return Map.copyOf(result);
    }

    private static String sign(byte[] secret, String canonical) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(
                    mac.doFinal(canonical.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to authenticate bridge request", ex);
        }
    }

    private static String sha256Hex(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable", ex);
        }
    }

    public static final class AuthenticationNotConfiguredException extends RuntimeException { }
    public static final class ReplayStoreUnavailableException extends RuntimeException {
        public ReplayStoreUnavailableException() { }
        public ReplayStoreUnavailableException(Throwable cause) { super(cause); }
    }
}
