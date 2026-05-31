package com.aarah.backend.payment.payglocal;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;

/**
 * Decodes PayGlocal browser-return {@code x-gl-token} JWT payload (middle segment only).
 * Fast-path hint only — callers must still run Status API reconciliation as fallback.
 */
public final class PayGlocalReturnTokenParser {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private PayGlocalReturnTokenParser() {
    }

    /**
     * Locates x-gl-token from return-page query parameters (case-insensitive key).
     */
    public static Optional<String> findTokenInQueryParams(Map<String, String> queryParams) {
        if (queryParams == null || queryParams.isEmpty()) {
            return Optional.empty();
        }
        for (Map.Entry<String, String> entry : queryParams.entrySet()) {
            if (entry.getKey() != null
                    && "x-gl-token".equalsIgnoreCase(entry.getKey().trim())
                    && entry.getValue() != null
                    && !entry.getValue().isBlank()) {
                return Optional.of(entry.getValue().trim());
            }
        }
        return Optional.empty();
    }

    /**
     * Parses JWT compact serialization: header.payload.signature — decodes payload segment only.
     */
    public static Optional<ReturnTokenPayload> parsePayload(String compactToken) {
        if (compactToken == null || compactToken.isBlank()) {
            return Optional.empty();
        }
        String[] parts = compactToken.trim().split("\\.", -1);
        if (parts.length != 3) {
            return Optional.empty();
        }
        if (parts[0].isBlank() || parts[1].isBlank()) {
            return Optional.empty();
        }
        try {
            byte[] payloadBytes = Base64.getUrlDecoder().decode(parts[1]);
            if (payloadBytes.length == 0) {
                return Optional.empty();
            }
            String json = new String(payloadBytes, StandardCharsets.UTF_8);
            JsonNode root = MAPPER.readTree(json);
            if (root == null || root.isNull() || !root.isObject()) {
                return Optional.empty();
            }
            String merchantTxnId = firstText(root, "merchantTxnId", "merchant_txn_id");
            String gid = firstText(root, "gid", "x-gl-gid", "x_gl_gid");
            String status = firstText(root, "status", "paymentStatus", "payment_status");
            String amount = firstText(root, "amount", "Amount", "totalAmount");
            if ((merchantTxnId == null || merchantTxnId.isBlank())
                    && (gid == null || gid.isBlank())
                    && (status == null || status.isBlank())) {
                return Optional.empty();
            }
            return Optional.of(new ReturnTokenPayload(
                    blankToNull(merchantTxnId),
                    blankToNull(gid),
                    blankToNull(status),
                    blankToNull(amount)));
        } catch (Exception ex) {
            return Optional.empty();
        }
    }

    public static Optional<ReturnTokenPayload> parseFromQueryParams(Map<String, String> queryParams) {
        return findTokenInQueryParams(queryParams).flatMap(PayGlocalReturnTokenParser::parsePayload);
    }

    private static String firstText(JsonNode node, String... keys) {
        for (String key : keys) {
            JsonNode value = node.get(key);
            if (value != null && !value.isNull() && !value.asText().isBlank()) {
                return value.asText().trim();
            }
        }
        return null;
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    public record ReturnTokenPayload(String merchantTxnId, String gid, String status, String amount) {

        public String effectiveGid() {
            return gid;
        }

        public boolean hasSuccessSignal() {
            return PayGlocalPaymentStatus.classify(status, null) == PayGlocalPaymentStatus.SUCCESS;
        }

        @Override
        public String toString() {
            return "ReturnTokenPayload{merchantTxnId="
                    + merchantTxnId
                    + ", gid="
                    + gid
                    + ", status="
                    + status
                    + ", amount="
                    + amount
                    + "}";
        }
    }
}
