package com.demo.upimesh.controller;

import com.demo.upimesh.model.MeshPacket;
import com.demo.upimesh.service.BridgeCredentialVerifier;
import com.demo.upimesh.service.BridgeIngestionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/bridge")
public class BridgeIngestionController {
    private static final int MAX_BODY_CHARS = 1_000_000;

    private final BridgeCredentialVerifier credentials;
    private final BridgeIngestionService ingestion;
    private final ObjectMapper objectMapper;

    public BridgeIngestionController(
            BridgeCredentialVerifier credentials,
            BridgeIngestionService ingestion,
            ObjectMapper objectMapper) {
        this.credentials = credentials;
        this.ingestion = ingestion;
        this.objectMapper = objectMapper;
    }

    @PostMapping(value = "/ingest", consumes = "application/json")
    public ResponseEntity<?> ingest(
            @RequestBody String rawBody,
            @RequestHeader(value = "X-Bridge-Node-Id", required = false) String bridgeNodeId,
            @RequestHeader(value = "X-Bridge-Timestamp", required = false) String timestamp,
            @RequestHeader(value = "X-Bridge-Nonce", required = false) String nonce,
            @RequestHeader(value = "X-Bridge-Signature", required = false) String signature,
            @RequestHeader(value = "X-Hop-Count", defaultValue = "0") int hopCount) {
        if (rawBody.getBytes(StandardCharsets.UTF_8).length > MAX_BODY_CHARS) {
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                    .body(Map.of("detail", "Bridge packet is too large"));
        }
        try {
            if (!credentials.verify(bridgeNodeId, timestamp, nonce, signature, hopCount, rawBody)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("detail", "Invalid, expired, or replayed bridge request"));
            }
        } catch (BridgeCredentialVerifier.AuthenticationNotConfiguredException ex) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("detail", "Bridge authentication is not configured"));
        } catch (BridgeCredentialVerifier.ReplayStoreUnavailableException ex) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("detail", "Bridge replay protection is unavailable"));
        }

        MeshPacket packet;
        try {
            packet = objectMapper.readValue(rawBody, MeshPacket.class);
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("detail", "Invalid bridge packet JSON"));
        }
        return ResponseEntity.ok(ingestion.ingest(packet, bridgeNodeId, hopCount));
    }
}
