package com.demo.upimesh.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Protects every operator/demo API route with a configured local service key. */
public final class OperatorApiKeyInterceptor implements HandlerInterceptor {
    private final String expectedKey;

    public OperatorApiKeyInterceptor(String expectedKey) {
        this.expectedKey = expectedKey == null ? "" : expectedKey;
    }

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler) throws IOException {
        if (expectedKey.getBytes(StandardCharsets.UTF_8).length < 32) {
            writeError(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    "Operator API authentication is not configured");
            return false;
        }

        String supplied = request.getHeader("X-Demo-Operator-Key");
        if (supplied == null || !MessageDigest.isEqual(
                expectedKey.getBytes(StandardCharsets.UTF_8),
                supplied.getBytes(StandardCharsets.UTF_8))) {
            writeError(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "Missing or invalid operator key");
            return false;
        }
        return true;
    }

    private static void writeError(HttpServletResponse response, int status, String detail)
            throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("{\"detail\":\"" + detail + "\"}");
    }
}
