package com.aarah.backend.upload.util;

import com.aarah.backend.upload.config.StorageProperties;

import java.net.URI;
import java.util.regex.Pattern;

/**
 * Resolves persisted image reference strings (storage key, legacy URL, local upload path).
 */
public final class MediaReferenceResolver {

    public enum ReferenceType {
        STORAGE_KEY,
        LEGACY_LOCAL,
        LEGACY_MANAGED_URL,
        EXTERNAL_URL
    }

    public record ResolvedReference(ReferenceType type, String value, String storageKey) {
    }

    private static final Pattern STORAGE_KEY_PATTERN = Pattern.compile("^[a-zA-Z0-9][a-zA-Z0-9/_\\.-]+$");

    private MediaReferenceResolver() {
    }

    public static ResolvedReference resolve(String rawReference,
                                            StorageProperties storageProperties,
                                            String publicBaseUrl) {
        if (rawReference == null || rawReference.isBlank()) {
            return new ResolvedReference(ReferenceType.EXTERNAL_URL, rawReference, null);
        }
        String trimmed = rawReference.trim();

        if (isLegacyLocal(trimmed, publicBaseUrl)) {
            String localKey = toLocalStorageKey(trimmed, publicBaseUrl);
            return new ResolvedReference(ReferenceType.LEGACY_LOCAL, trimmed, localKey);
        }

        if (isStorageKey(trimmed, storageProperties)) {
            return new ResolvedReference(ReferenceType.STORAGE_KEY, trimmed, normalizeKey(trimmed));
        }

        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            String extracted = extractKeyFromUrl(trimmed, storageProperties, publicBaseUrl);
            if (extracted != null) {
                return new ResolvedReference(ReferenceType.LEGACY_MANAGED_URL, trimmed, extracted);
            }
            return new ResolvedReference(ReferenceType.EXTERNAL_URL, trimmed, null);
        }

        if (trimmed.startsWith("/") && !trimmed.startsWith("/uploads/")) {
            return new ResolvedReference(ReferenceType.EXTERNAL_URL, trimmed, null);
        }

        return new ResolvedReference(ReferenceType.EXTERNAL_URL, trimmed, null);
    }

    /**
     * Resolves a deletable storage key from any managed reference form.
     */
    public static String resolveStorageKeyForDelete(String rawReference,
                                                      StorageProperties storageProperties,
                                                      String publicBaseUrl) {
        ResolvedReference resolved = resolve(rawReference, storageProperties, publicBaseUrl);
        return switch (resolved.type()) {
            case STORAGE_KEY, LEGACY_MANAGED_URL -> resolved.storageKey();
            case LEGACY_LOCAL -> resolved.storageKey();
            case EXTERNAL_URL -> null;
        };
    }

    public static boolean isLegacyLocal(String reference, String publicBaseUrl) {
        if (reference == null || reference.isBlank()) {
            return false;
        }
        String trimmed = reference.trim();
        if (trimmed.startsWith("/uploads/") || trimmed.startsWith("uploads/")) {
            return true;
        }
        String base = ManagedMediaUrlHelper.normalizeBaseUrl(publicBaseUrl);
        return base != null && trimmed.startsWith(base + "/uploads/");
    }

    private static String toLocalStorageKey(String reference, String publicBaseUrl) {
        String trimmed = reference.trim();
        if (trimmed.startsWith("/uploads/")) {
            return trimmed;
        }
        if (trimmed.startsWith("uploads/")) {
            return "/" + trimmed;
        }
        String base = ManagedMediaUrlHelper.normalizeBaseUrl(publicBaseUrl);
        if (base != null && trimmed.startsWith(base)) {
            String path = trimmed.substring(base.length());
            return path.startsWith("/") ? path : "/" + path;
        }
        return trimmed;
    }

    private static boolean isStorageKey(String value, StorageProperties storageProperties) {
        if (value.startsWith("http://") || value.startsWith("https://") || value.startsWith("/uploads/")) {
            return false;
        }
        String prefix = ManagedMediaUrlHelper.normalizeKeyPrefix(storageProperties.getS3().getKeyPrefix());
        if (value.startsWith(prefix + "/")) {
            return STORAGE_KEY_PATTERN.matcher(value).matches();
        }
        return false;
    }

    private static String normalizeKey(String key) {
        String trimmed = key.trim().replace('\\', '/');
        while (trimmed.startsWith("/")) {
            trimmed = trimmed.substring(1);
        }
        return trimmed;
    }

    private static String extractKeyFromUrl(String url,
                                            StorageProperties storageProperties,
                                            String publicBaseUrl) {
        String fromManagedBase = ManagedMediaUrlHelper.extractS3Key(url, storageProperties);
        if (fromManagedBase != null) {
            return fromManagedBase;
        }

        String prefix = ManagedMediaUrlHelper.normalizeKeyPrefix(storageProperties.getS3().getKeyPrefix());
        try {
            URI uri = URI.create(url);
            String path = uri.getPath();
            if (path == null || path.isBlank()) {
                return null;
            }
            String normalized = path.startsWith("/") ? path.substring(1) : path;
            int prefixIndex = normalized.indexOf(prefix + "/");
            if (prefixIndex >= 0) {
                return normalized.substring(prefixIndex);
            }
            if (normalized.startsWith(prefix + "/")) {
                return normalized;
            }
        } catch (IllegalArgumentException ignored) {
            return null;
        }

        String base = ManagedMediaUrlHelper.normalizeBaseUrl(publicBaseUrl);
        if (base != null && url.startsWith(base + "/")) {
            return url.substring((base + "/").length());
        }
        return null;
    }

    public static boolean isExternalUrl(String reference, StorageProperties storageProperties, String publicBaseUrl) {
        return resolve(reference, storageProperties, publicBaseUrl).type() == ReferenceType.EXTERNAL_URL;
    }
}
