package com.aarah.backend.upload.util;

import java.time.Year;
import java.util.Locale;
import java.util.UUID;

/**
 * Builds structured object keys for stored media.
 */
public final class StorageKeyGenerator {

    private StorageKeyGenerator() {
    }

    /**
     * @return key like {@code aarah/product/2026/uuid.webp}
     */
    public static String buildKey(String keyPrefix, String context, String extension) {
        String prefix = normalizeSegment(keyPrefix, "aarah");
        String ctx = normalizeContext(context);
        int year = Year.now().getValue();
        String ext = extension.startsWith(".") ? extension : "." + extension;
        return prefix + "/" + ctx + "/" + year + "/" + UUID.randomUUID() + ext;
    }

    public static String normalizeContext(String context) {
        if (context == null || context.isBlank()) {
            return "general";
        }
        String normalized = context.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "banners" -> "banner";
            case "product", "category", "banner", "instagram", "videos", "general" -> normalized;
            default -> "general";
        };
    }

    private static String normalizeSegment(String value, String fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        String trimmed = value.trim().replace('\\', '/');
        while (trimmed.startsWith("/")) {
            trimmed = trimmed.substring(1);
        }
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        if (trimmed.contains("..")) {
            return fallback;
        }
        return trimmed.isEmpty() ? fallback : trimmed;
    }
}
