package com.aarah.backend.payment.payglocal;

import java.util.Locale;
import java.util.Set;

/**
 * Maps PayGlocal gateway statuses (and reason codes) to internal payment lifecycle categories.
 */
public enum PayGlocalPaymentStatus {
    SUCCESS,
    FAILURE,
    PENDING,
    UNKNOWN;

    private static final Set<String> SUCCESS_REASON_CODES = Set.of("GL-201-001");

    public static PayGlocalPaymentStatus classify(String gatewayStatus) {
        return classify(gatewayStatus, null);
    }

    /**
     * @param gatewayStatus PayGlocal status string (e.g. {@code Sent For Capture}, {@code SENT_FOR_CAPTURE})
     * @param reasonCode    PayGlocal reason code (e.g. {@code GL-201-001}) when present on status API response
     */
    public static PayGlocalPaymentStatus classify(String gatewayStatus, String reasonCode) {
        String normalized = normalize(gatewayStatus);

        if (isExplicitFailure(normalized)) {
            return FAILURE;
        }

        if (isExplicitSuccess(normalized)) {
            return SUCCESS;
        }

        if (isSuccessReasonCode(reasonCode) && !isExplicitFailure(normalized)) {
            return SUCCESS;
        }

        if (isExplicitPending(normalized)) {
            return PENDING;
        }

        return UNKNOWN;
    }

    /** Normalize human-readable PayGlocal statuses for comparison. */
    public static String normalize(String gatewayStatus) {
        if (gatewayStatus == null || gatewayStatus.isBlank()) {
            return "";
        }
        return gatewayStatus
                .trim()
                .toUpperCase(Locale.ROOT)
                .replace(' ', '_')
                .replace('-', '_');
    }

    static boolean isSuccessReasonCode(String reasonCode) {
        if (reasonCode == null || reasonCode.isBlank()) {
            return false;
        }
        return SUCCESS_REASON_CODES.contains(reasonCode.trim().toUpperCase(Locale.ROOT));
    }

    private static boolean isExplicitSuccess(String normalized) {
        if (normalized.isEmpty()) {
            return false;
        }
        return "SENT_FOR_CAPTURE".equals(normalized)
                || "AUTHORIZED".equals(normalized)
                || "PENDING_SETTLEMENT".equals(normalized)
                || "CAPTURED".equals(normalized)
                || "SUCCEEDED".equals(normalized)
                || "PAID".equals(normalized)
                || "SETTLED".equals(normalized)
                || normalized.contains("SUCCESS")
                || normalized.contains("CAPTURED")
                || normalized.endsWith("_CAPTURE")
                || normalized.contains("FOR_CAPTURE");
    }

    private static boolean isExplicitFailure(String normalized) {
        if (normalized.isEmpty()) {
            return false;
        }
        if (normalized.contains("UNAUTHORIZED") || normalized.contains("NOT_AUTHORIZED")) {
            return true;
        }
        return "ABANDONED".equals(normalized)
                || "CUSTOMER_CANCELLED".equals(normalized)
                || "AUTHENTICATION_TIMEOUT".equals(normalized)
                || "ISSUER_DECLINE".equals(normalized)
                || "GENERAL_DECLINE".equals(normalized)
                || "REQUEST_ERROR".equals(normalized)
                || "SYSTEM_ERROR".equals(normalized)
                || normalized.contains("FAIL")
                || normalized.contains("DECLINE")
                || normalized.contains("CANCEL");
    }

    private static boolean isExplicitPending(String normalized) {
        return "INPROGRESS".equals(normalized)
                || "IN_PROGRESS".equals(normalized)
                || "PENDING".equals(normalized)
                || "PROCESSING".equals(normalized)
                || "INITIATED".equals(normalized)
                || "REDIRECT".equals(normalized);
    }
}
