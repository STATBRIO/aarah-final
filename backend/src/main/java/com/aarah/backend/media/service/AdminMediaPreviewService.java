package com.aarah.backend.media.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

/**
 * Short-lived signed URLs for admin image preview ({@code <img>} cannot send JWT headers).
 */
@Service
public class AdminMediaPreviewService {

    private static final long DEFAULT_TTL_SECONDS = 3600;

    private final byte[] signingKey;

    public AdminMediaPreviewService(@Value("${app.media.preview-signing-secret:${jwt.secret}}") String signingSecret) {
        if (signingSecret == null || signingSecret.isBlank()) {
            throw new IllegalStateException("app.media.preview-signing-secret or jwt.secret is required");
        }
        this.signingKey = signingSecret.getBytes(StandardCharsets.UTF_8);
    }

    public String previewPath(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            return null;
        }
        long expiresAt = Instant.now().getEpochSecond() + DEFAULT_TTL_SECONDS;
        String signature = sign(storageKey, expiresAt);
        String encodedKey = URLEncoder.encode(storageKey.trim(), StandardCharsets.UTF_8);
        return "/api/admin/media/preview?key=" + encodedKey + "&exp=" + expiresAt + "&sig=" + signature;
    }

    public boolean isValidPreviewRequest(String storageKey, long expiresAt, String signature) {
        if (storageKey == null || storageKey.isBlank() || signature == null || signature.isBlank()) {
            return false;
        }
        if (expiresAt < Instant.now().getEpochSecond()) {
            return false;
        }
        String expected = sign(storageKey.trim(), expiresAt);
        return constantTimeEquals(expected, signature.trim());
    }

    private String sign(String storageKey, long expiresAt) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(signingKey, "HmacSHA256"));
            byte[] digest = mac.doFinal((storageKey + "|" + expiresAt).getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to sign media preview URL", e);
        }
    }

    private static boolean constantTimeEquals(String left, String right) {
        if (left.length() != right.length()) {
            return false;
        }
        int result = 0;
        for (int i = 0; i < left.length(); i++) {
            result |= left.charAt(i) ^ right.charAt(i);
        }
        return result == 0;
    }
}
