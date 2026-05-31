package com.aarah.backend.payment.payglocal;

/**
 * PayGlocal initiate authentication strategy.
 * <ul>
 *   <li>{@link #JWE} — PayDirect-style RSA JWE body + {@code x-gl-token-external} (legacy default)</li>
 *   <li>{@link #API_KEY} — PayCollect-style plain JSON + {@code x-gl-auth}</li>
 * </ul>
 */
public enum PayGlocalAuthMode {

    JWE("jwe"),
    API_KEY("api-key");

    private final String configValue;

    PayGlocalAuthMode(String configValue) {
        this.configValue = configValue;
    }

    public String getConfigValue() {
        return configValue;
    }

    public static PayGlocalAuthMode fromConfig(String value) {
        if (value == null || value.isBlank()) {
            return JWE;
        }
        String normalized = value.trim().toLowerCase();
        if ("api-key".equals(normalized) || "api_key".equals(normalized) || "apikey".equals(normalized)) {
            return API_KEY;
        }
        if ("jwe".equals(normalized) || "rsa".equals(normalized)) {
            return JWE;
        }
        throw new IllegalArgumentException(
                "Invalid payglocal.auth-mode: " + value + " (expected 'jwe' or 'api-key')");
    }
}
