package com.aarah.backend.payment.payglocal.logging;

import org.springframework.http.HttpHeaders;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Redacts secrets, tokens, and key material from PayGlocal log fields.
 */
public final class PayGlocalLogMasker {

    private static final Set<String> SENSITIVE_HEADER_NAMES = Set.of(
            "x-gl-auth",
            "x-gl-token-external",
            "authorization",
            "cookie",
            "x-gl-webhook-secret");

    private static final Set<String> SENSITIVE_FIELD_NAMES = Set.of(
            "apikey",
            "api_key",
            "token",
            "secret",
            "password",
            "digest",
            "pem",
            "privatekey",
            "merchantprivatekey");

    private static final Pattern PEM_BLOCK =
            Pattern.compile("-----BEGIN [A-Z ]+-----[\\s\\S]*?-----END [A-Z ]+-----");

    private PayGlocalLogMasker() {
    }

    public static String maskSecret(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        if (value.length() <= 8) {
            return "[REDACTED len=" + value.length() + "]";
        }
        return "[REDACTED len=" + value.length() + " suffix=" + value.substring(value.length() - 4) + "]";
    }

    public static String maskHeader(String name, String value) {
        if (value == null) {
            return null;
        }
        if (name != null && SENSITIVE_HEADER_NAMES.contains(name.toLowerCase(Locale.ROOT))) {
            return maskSecret(value);
        }
        return value;
    }

    public static Map<String, String> maskHeaders(HttpHeaders headers) {
        if (headers == null || headers.isEmpty()) {
            return Map.of();
        }
        Map<String, String> masked = new LinkedHashMap<>();
        headers.forEach((name, values) -> {
            String joined = values != null && !values.isEmpty() ? String.join(",", values) : "";
            masked.put(name, maskHeader(name, joined));
        });
        return masked;
    }

    public static Map<String, String> maskHeaders(Map<String, String> headers) {
        if (headers == null || headers.isEmpty()) {
            return Map.of();
        }
        Map<String, String> masked = new LinkedHashMap<>();
        headers.forEach((name, value) -> masked.put(name, maskHeader(name, value)));
        return masked;
    }

    public static String maskJoseCompact(String compact) {
        if (compact == null || compact.isBlank()) {
            return "";
        }
        String[] parts = compact.split("\\.", -1);
        if (parts.length == 3) {
            return "JWS[headerLen=" + parts[0].length()
                    + ",payloadLen=" + parts[1].length()
                    + ",signatureLen=" + parts[2].length() + "]";
        }
        if (parts.length == 5) {
            return "JWE[headerLen=" + parts[0].length()
                    + ",encryptedKeyLen=" + parts[1].length()
                    + ",ivLen=" + parts[2].length()
                    + ",cipherLen=" + parts[3].length()
                    + ",tagLen=" + parts[4].length() + "]";
        }
        return "JOSE[len=" + compact.length() + "]";
    }

    public static String maskPemReference(String source) {
        if (source == null || source.isBlank()) {
            return "";
        }
        if (source.contains("-----BEGIN")) {
            return "[PEM_REDACTED len=" + source.length() + "]";
        }
        return source;
    }

    public static String maskPayload(String payload) {
        if (payload == null) {
            return null;
        }
        if (PEM_BLOCK.matcher(payload).find()) {
            return PEM_BLOCK.matcher(payload).replaceAll("[PEM_BLOCK_REDACTED]");
        }
        return payload;
    }

    public static String maskFieldName(String fieldName, Object value) {
        if (value == null) {
            return null;
        }
        String normalized = fieldName == null
                ? ""
                : fieldName.toLowerCase(Locale.ROOT).replace("-", "").replace("_", "");
        if (SENSITIVE_FIELD_NAMES.stream().anyMatch(normalized::contains)) {
            return maskSecret(String.valueOf(value));
        }
        return String.valueOf(value);
    }

    public static String truncate(String value, int maxLen) {
        if (value == null) {
            return null;
        }
        if (value.length() <= maxLen) {
            return value;
        }
        return value.substring(0, maxLen) + "...[truncated len=" + value.length() + "]";
    }
}
