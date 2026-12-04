package com.demo.upimesh;

import com.demo.upimesh.service.BridgeCredentialVerifier;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class BridgeCredentialVerifierTest {
    private static final byte[] SECRET = new byte[32];
    private static final String BODY = "{\"packetId\":\"test\"}";
    private static final String BRIDGE = "bridge-a";
    private static final String NONCE = "0123456789abcdef0123456789abcdef";

    @SuppressWarnings("unchecked")
    private static StringRedisTemplate redis(ValueOperations<String, String> values) {
        StringRedisTemplate template = mock(StringRedisTemplate.class);
        when(template.opsForValue()).thenReturn(values);
        return template;
    }

    @SuppressWarnings("unchecked")
    private static ValueOperations<String, String> valueOperations(Boolean result) {
        ValueOperations<String, String> values = mock(ValueOperations.class);
        when(values.setIfAbsent(anyString(), eq("1"), any(Duration.class))).thenReturn(result);
        return values;
    }

    private static BridgeCredentialVerifier verifier(StringRedisTemplate redis) {
        String encoded = Base64.getUrlEncoder().withoutPadding().encodeToString(SECRET);
        return new BridgeCredentialVerifier(BRIDGE + "=" + encoded, redis);
    }

    private static String signature(String body, String timestamp, int hops) throws Exception {
        String bodyHash = HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(body.getBytes(StandardCharsets.UTF_8)));
        String canonical = String.join("\n", "POST", "/api/bridge/ingest", BRIDGE,
                timestamp, NONCE, Integer.toString(hops), bodyHash);
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRET, "HmacSHA256"));
        return Base64.getUrlEncoder().withoutPadding().encodeToString(
                mac.doFinal(canonical.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void acceptsSignedFreshRequestOnce() throws Exception {
        var values = valueOperations(true);
        var verifier = verifier(redis(values));
        String timestamp = Long.toString(Instant.now().getEpochSecond());

        assertTrue(verifier.verify(BRIDGE, timestamp, NONCE, signature(BODY, timestamp, 2), 2, BODY));
        verify(values).setIfAbsent("upi:bridge:nonce:" + BRIDGE + ":" + NONCE,
                "1", Duration.ofMinutes(2));
    }

    @Test
    void rejectsTamperingExpiredRequestsAndReplays() throws Exception {
        var values = valueOperations(false);
        var verifier = verifier(redis(values));
        String timestamp = Long.toString(Instant.now().getEpochSecond());
        String validSignature = signature(BODY, timestamp, 2);

        assertFalse(verifier.verify(BRIDGE, timestamp, NONCE, validSignature, 2, BODY + " "));
        assertFalse(verifier.verify(BRIDGE, Long.toString(Instant.now().minusSeconds(120).getEpochSecond()),
                NONCE, validSignature, 2, BODY));
        assertFalse(verifier.verify(BRIDGE, timestamp, NONCE, validSignature, 2, BODY));
        verify(values, times(1)).setIfAbsent(anyString(), eq("1"), any(Duration.class));
    }

    @Test
    void failsClosedWithoutConfiguredCredentialsOrReplayStore() {
        var empty = new BridgeCredentialVerifier("", mock(StringRedisTemplate.class));
        assertThrows(BridgeCredentialVerifier.AuthenticationNotConfiguredException.class,
                () -> empty.verify(BRIDGE, "1", NONCE, "signature", 0, BODY));

        var verifier = verifier(redis(valueOperations(null)));
        String timestamp = Long.toString(Instant.now().getEpochSecond());
        assertThrows(BridgeCredentialVerifier.ReplayStoreUnavailableException.class,
                () -> verifier.verify(BRIDGE, timestamp, NONCE,
                        signatureUnchecked(BODY, timestamp, 0), 0, BODY));
    }

    private static String signatureUnchecked(String body, String timestamp, int hops) {
        try {
            return signature(body, timestamp, hops);
        } catch (Exception ex) {
            throw new AssertionError(ex);
        }
    }
}
