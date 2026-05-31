package com.aarah.backend.payment.payglocal.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.StringJoiner;

/**
 * Structured PayGlocal logs with fixed prefixes and automatic MDC correlation fields.
 */
public final class PayGlocalStructuredLog {

    public static final String PREFIX_REQUEST = "[PAYGLOCAL REQUEST]";
    public static final String PREFIX_RESPONSE = "[PAYGLOCAL RESPONSE]";
    public static final String PREFIX_CALLBACK = "[PAYGLOCAL CALLBACK]";
    public static final String PREFIX_ERROR = "[PAYGLOCAL ERROR]";
    public static final String PREFIX_TOKEN = "[PAYGLOCAL TOKEN]";

    private static final Logger LOG = LoggerFactory.getLogger("com.aarah.backend.payment.payglocal");

    private PayGlocalStructuredLog() {
    }

    public static void request(Map<String, Object> fields) {
        emit(PREFIX_REQUEST, fields, false);
    }

    public static void requestDebug(Map<String, Object> debugFields) {
        if (!LOG.isDebugEnabled() || debugFields == null || debugFields.isEmpty()) {
            return;
        }
        emit(PREFIX_REQUEST, debugFields, true);
    }

    public static void response(Map<String, Object> fields) {
        emit(PREFIX_RESPONSE, fields, false);
    }

    public static void responseDebug(Map<String, Object> debugFields) {
        if (!LOG.isDebugEnabled() || debugFields == null || debugFields.isEmpty()) {
            return;
        }
        emit(PREFIX_RESPONSE, debugFields, true);
    }

    public static void callback(Map<String, Object> fields) {
        emit(PREFIX_CALLBACK, fields, false);
    }

    public static void token(Map<String, Object> fields) {
        emit(PREFIX_TOKEN, fields, false);
    }

    public static void callbackDebug(Map<String, Object> debugFields) {
        if (!LOG.isDebugEnabled() || debugFields == null || debugFields.isEmpty()) {
            return;
        }
        emit(PREFIX_CALLBACK, debugFields, true);
    }

    public static void error(String message, Throwable throwable, Map<String, Object> fields) {
        Map<String, Object> merged = new LinkedHashMap<>();
        if (fields != null) {
            merged.putAll(fields);
        }
        merged.putIfAbsent("message", message);
        if (throwable != null) {
            LOG.error("{} {}{}", PREFIX_ERROR, formatLine(merged), correlationSuffix(), throwable);
        } else {
            LOG.error("{} {}{}", PREFIX_ERROR, formatLine(merged), correlationSuffix());
        }
    }

    public static void error(String message, Map<String, Object> fields) {
        error(message, null, fields);
    }

    public static Map<String, Object> fields() {
        return new LinkedHashMap<>();
    }

    public static Map<String, Object> headerFields(HttpHeaders headers) {
        return Map.of("requestHeaders", PayGlocalLogMasker.maskHeaders(headers));
    }

    public static Map<String, Object> headerFields(Map<String, String> headers) {
        return Map.of("callbackHeaders", PayGlocalLogMasker.maskHeaders(headers));
    }

    private static void emit(String prefix, Map<String, Object> fields, boolean debugOnly) {
        String line = formatLine(fields) + correlationSuffix();
        if (debugOnly) {
            LOG.debug("{} {}", prefix, line);
        } else {
            LOG.info("{} {}", prefix, line);
        }
    }

    private static String formatLine(Map<String, Object> fields) {
        StringJoiner joiner = new StringJoiner(" ");
        if (fields != null) {
            fields.forEach((key, value) -> {
                if (value != null) {
                    joiner.add(key + "=" + sanitizeValue(key, value));
                }
            });
        }
        return joiner.toString();
    }

    private static String sanitizeValue(String key, Object value) {
        if (value instanceof Map<?, ?> map) {
            StringBuilder sb = new StringBuilder("{");
            StringJoiner inner = new StringJoiner(", ");
            map.forEach((k, v) -> inner.add(k + "=" + PayGlocalLogMasker.maskFieldName(String.valueOf(k), v)));
            sb.append(inner).append("}");
            return sb.toString();
        }
        return PayGlocalLogMasker.maskFieldName(key, value);
    }

    private static String correlationSuffix() {
        StringJoiner joiner = new StringJoiner(" ", " ", "");
        appendMdc(joiner, PayGlocalCorrelation.MDC_CORRELATION_ID, "correlationId");
        appendMdc(joiner, PayGlocalCorrelation.MDC_MERCHANT_TXN_ID, "merchantTxnId");
        appendMdc(joiner, PayGlocalCorrelation.MDC_ORDER_ID, "orderId");
        String suffix = joiner.toString().trim();
        return suffix.isEmpty() ? "" : " " + suffix;
    }

    private static void appendMdc(StringJoiner joiner, String mdcKey, String label) {
        String value = MDC.get(mdcKey);
        if (value != null && !value.isBlank()) {
            joiner.add(label + "=" + value);
        }
    }
}
