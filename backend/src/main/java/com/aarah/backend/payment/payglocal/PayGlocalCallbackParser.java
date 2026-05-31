package com.aarah.backend.payment.payglocal;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Parses PayGlocal callback payloads (JSON or {@code application/x-www-form-urlencoded}).
 */
public final class PayGlocalCallbackParser {

    private static final Logger log = LoggerFactory.getLogger(PayGlocalCallbackParser.class);

    private PayGlocalCallbackParser() {
    }

    public static ParsedCallback parse(String rawPayload, ObjectMapper objectMapper) {
        ParsedCallback parsed = new ParsedCallback();
        if (rawPayload == null || rawPayload.isBlank()) {
            return parsed;
        }
        String trimmed = rawPayload.trim();
        if (trimmed.startsWith("{")) {
            parseJson(trimmed, objectMapper, parsed);
        } else if (trimmed.contains("=")) {
            parseForm(trimmed, parsed);
        } else {
            parseJson(trimmed, objectMapper, parsed);
        }
        return parsed;
    }

    private static void parseJson(String json, ObjectMapper objectMapper, ParsedCallback parsed) {
        try {
            JsonNode root = objectMapper.readTree(json);
            parsed.gid = firstText(root, "gid", "gatewayTransactionId");
            parsed.merchantTxnId = firstText(root, "merchantTxnId", "merchant_txn_id");
            parsed.merchantUniqueId = firstText(root, "merchantUniqueId", "merchant_unique_id");
            parsed.status = firstText(root, "status", "paymentStatus", "payment_status");
            if (parsed.gid == null || parsed.merchantTxnId == null || parsed.status == null) {
                JsonNode data = root.path("data");
                if (!data.isMissingNode()) {
                    if (parsed.gid == null) {
                        parsed.gid = firstText(data, "gid");
                    }
                    if (parsed.merchantTxnId == null) {
                        parsed.merchantTxnId = firstText(data, "merchantTxnId");
                    }
                    if (parsed.merchantUniqueId == null) {
                        parsed.merchantUniqueId = firstText(data, "merchantUniqueId");
                    }
                    if (parsed.status == null) {
                        parsed.status = firstText(data, "status", "paymentStatus");
                    }
                }
            }
        } catch (Exception ex) {
            log.warn("PayGlocal callback JSON parse failed: {}", ex.getMessage());
        }
    }

    private static void parseForm(String formBody, ParsedCallback parsed) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (String pair : formBody.split("&")) {
            int eq = pair.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            String key = decode(pair.substring(0, eq));
            String value = decode(pair.substring(eq + 1));
            fields.put(key, value);
        }
        parsed.gid = fields.getOrDefault("gid", fields.get("gatewayTransactionId"));
        parsed.merchantTxnId = fields.getOrDefault("merchantTxnId", fields.get("merchant_txn_id"));
        parsed.merchantUniqueId = fields.getOrDefault("merchantUniqueId", fields.get("merchant_unique_id"));
        parsed.status = fields.getOrDefault("status", fields.get("paymentStatus"));
    }

    private static String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    private static String firstText(JsonNode node, String... keys) {
        if (node == null || node.isMissingNode()) {
            return null;
        }
        for (String key : keys) {
            JsonNode v = node.get(key);
            if (v != null && !v.isNull() && !v.asText().isBlank()) {
                return v.asText();
            }
        }
        return null;
    }

    public static final class ParsedCallback {
        public String gid;
        public String merchantTxnId;
        public String merchantUniqueId;
        public String status;

        public String idempotencyKey() {
            String id = gid != null && !gid.isBlank() ? gid : merchantUniqueId;
            if (id == null || id.isBlank()) {
                id = merchantTxnId;
            }
            String st = status == null ? "UNKNOWN" : status.trim().toUpperCase();
            return "cb-" + id + "-" + st;
        }
    }
}
