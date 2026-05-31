package com.aarah.backend.payment.payglocal;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.http.HttpHeaders;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Builds JSON persisted to {@code payment_transactions.raw_initiate_response} with HTTP + gateway body.
 */
public final class PayGlocalInitiateAuditEnvelope {

    private PayGlocalInitiateAuditEnvelope() {
    }

    public static String build(ObjectMapper objectMapper,
                               String authMode,
                               int httpStatus,
                               HttpHeaders responseHeaders,
                               String rawBody,
                               PayGlocalInitiateResponseValidator.ValidationResult validation) {
        return build(objectMapper, authMode, httpStatus, responseHeaders, rawBody, validation, null);
    }

    public static String build(ObjectMapper objectMapper,
                               String authMode,
                               int httpStatus,
                               HttpHeaders responseHeaders,
                               String rawBody,
                               PayGlocalInitiateResponseValidator.ValidationResult validation,
                               String merchantCallbackURL) {
        try {
            ObjectNode root = objectMapper.createObjectNode();
            root.put("authMode", authMode);
            root.put("httpStatus", httpStatus);
            if (merchantCallbackURL != null && !merchantCallbackURL.isBlank()) {
                root.put("merchantCallbackURL", merchantCallbackURL);
            }
            root.set("responseHeaders", objectMapper.valueToTree(sanitizeHeaders(responseHeaders)));
            if (rawBody != null && !rawBody.isBlank()) {
                try {
                    JsonNode body = objectMapper.readTree(rawBody);
                    root.set("body", body);
                } catch (Exception e) {
                    root.put("rawBody", rawBody);
                }
            }
            if (validation != null) {
                ObjectNode v = objectMapper.createObjectNode();
                v.put("success", validation.success());
                if (validation.decision() != null) {
                    v.put("decision", validation.decision());
                }
                if (!validation.success()) {
                    v.put("failureCode", validation.failureCode());
                    v.put("failureMessage", validation.failureMessage());
                }
                root.set("validation", v);
            }
            return objectMapper.writeValueAsString(root);
        } catch (Exception e) {
            return rawBody != null ? rawBody : "{}";
        }
    }

    private static Map<String, String> sanitizeHeaders(HttpHeaders headers) {
        Map<String, String> map = new LinkedHashMap<>();
        if (headers == null) {
            return map;
        }
        headers.forEach((name, values) -> {
            if (values == null || values.isEmpty()) {
                return;
            }
            String lower = name.toLowerCase();
            if (lower.contains("auth") || lower.contains("token") || lower.contains("secret")) {
                map.put(name, "[redacted]");
            } else {
                map.put(name, values.get(0));
            }
        });
        return map;
    }
}
