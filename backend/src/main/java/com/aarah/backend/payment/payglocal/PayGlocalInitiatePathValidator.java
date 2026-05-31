package com.aarah.backend.payment.payglocal;

import java.util.regex.Pattern;

/**
 * Validates PayGlocal initiate API path configuration at startup.
 */
public final class PayGlocalInitiatePathValidator {

    private static final Pattern VALID_PATH = Pattern.compile(
            "^/gl/v1/payments/initiate(/paycollect|/paydirect)?$");

    private PayGlocalInitiatePathValidator() {
    }

    public static void validateOrThrow(String initiatePath) {
        if (initiatePath == null || initiatePath.isBlank()) {
            throw new IllegalStateException(
                    "payglocal.initiate-path is empty — expected e.g. /gl/v1/payments/initiate/paycollect");
        }
        String normalized = initiatePath.trim();
        if (!normalized.startsWith("/")) {
            normalized = "/" + normalized;
        }
        if (normalized.contains("}") || normalized.contains("{")) {
            throw new IllegalStateException(
                    "payglocal.initiate-path appears malformed (unresolved placeholder): " + initiatePath);
        }
        if (!Character.isLetterOrDigit(normalized.charAt(normalized.length() - 1))) {
            throw new IllegalStateException(
                    "payglocal.initiate-path has invalid trailing characters: " + initiatePath);
        }
        if (!VALID_PATH.matcher(normalized).matches()) {
            throw new IllegalStateException(
                    "payglocal.initiate-path is not a known PayGlocal initiate endpoint: "
                            + initiatePath
                            + " — expected /gl/v1/payments/initiate, /initiate/paycollect, or /initiate/paydirect");
        }
    }

    public static String normalize(String initiatePath) {
        if (initiatePath == null || initiatePath.isBlank()) {
            return "/gl/v1/payments/initiate/paycollect";
        }
        String normalized = initiatePath.trim();
        return normalized.startsWith("/") ? normalized : "/" + normalized;
    }
}
