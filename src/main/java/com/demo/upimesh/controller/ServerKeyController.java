package com.demo.upimesh.controller;

import com.demo.upimesh.crypto.ServerKeyHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Public-key discovery endpoint; it never returns the server private key. */
@RestController
@RequestMapping("/api")
public class ServerKeyController {
    private final ServerKeyHolder serverKey;

    public ServerKeyController(ServerKeyHolder serverKey) {
        this.serverKey = serverKey;
    }

    @GetMapping("/server-key")
    public Map<String, String> getServerPublicKey() {
        return Map.of(
                "publicKey", serverKey.getPublicKeyBase64(),
                "algorithm", "RSA-2048 / OAEP-SHA256",
                "hybridScheme", "RSA-OAEP encrypts an AES-256-GCM session key"
        );
    }
}
