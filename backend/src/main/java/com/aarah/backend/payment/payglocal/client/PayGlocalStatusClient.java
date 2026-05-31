package com.aarah.backend.payment.payglocal.client;

import com.aarah.backend.payment.payglocal.config.PayGlocalProperties;
import com.aarah.backend.payment.payglocal.dto.PayGlocalStatusResponse;
import com.aarah.backend.payment.payglocal.logging.PayGlocalLogMasker;
import com.aarah.backend.payment.payglocal.logging.PayGlocalStructuredLog;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.net.SocketTimeoutException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * PayGlocal Transaction Status Check API ({@code GET /gl/v1/payments/{id}/status}) with {@code x-gl-auth}.
 */
@Component
public class PayGlocalStatusClient {

    private static final String HEADER_API_KEY = "x-gl-auth";

    private final PayGlocalProperties properties;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public PayGlocalStatusClient(PayGlocalProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(properties.getStatusConnectTimeoutMs());
        factory.setReadTimeout(properties.getStatusReadTimeoutMs());
        this.restClient = RestClient.builder()
                .baseUrl(properties.getBaseUrl().replaceAll("/+$", ""))
                .requestFactory(factory)
                .build();
    }

    /**
     * @param statusId GID or merchantUniqueId
     */
    public PayGlocalStatusResponse fetchStatus(String statusId) {
        if (statusId == null || statusId.isBlank()) {
            throw new PayGlocalApiException("EMPTY_GID: Status check requires gid or merchantUniqueId");
        }
        String apiKey = properties.getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            throw new PayGlocalApiException("AUTH_MISSING: PayGlocal API key (payglocal.api-key) is not configured");
        }

        String path = properties.statusPath(statusId.trim());
        String baseUrl = properties.getBaseUrl().replaceAll("/+$", "");
        String endpoint = baseUrl + path;

        Map<String, String> outboundHeaders = new LinkedHashMap<>();
        outboundHeaders.put(HEADER_API_KEY, apiKey);
        outboundHeaders.put(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE);

        int maxAttempts = Math.max(1, properties.getStatusMaxRetries() + 1);
        Exception lastError = null;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            Map<String, Object> requestInfo = PayGlocalStructuredLog.fields();
            requestInfo.put("operation", "status");
            requestInfo.put("baseUrl", baseUrl);
            requestInfo.put("endpoint", endpoint);
            requestInfo.put("statusId", statusId);
            requestInfo.put("retryAttempt", attempt);
            requestInfo.put("maxAttempts", maxAttempts);
            requestInfo.put("requestHeaders", PayGlocalLogMasker.maskHeaders(outboundHeaders));
            PayGlocalStructuredLog.request(requestInfo);

            try {
                String rawBody = restClient.get()
                        .uri(path)
                        .accept(MediaType.APPLICATION_JSON)
                        .header(HEADER_API_KEY, apiKey)
                        .header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                        .retrieve()
                        .body(String.class);

                if (rawBody == null || rawBody.isBlank()) {
                    throw new PayGlocalApiException("INVALID_RESPONSE: Empty PayGlocal status response");
                }

                PayGlocalStatusResponse response = objectMapper.readValue(rawBody, PayGlocalStatusResponse.class);
                String gatewayStatus = response.effectiveGatewayStatus();

                Map<String, Object> responseInfo = PayGlocalStructuredLog.fields();
                responseInfo.put("operation", "status");
                responseInfo.put("endpoint", endpoint);
                responseInfo.put("statusId", statusId);
                responseInfo.put("httpStatus", 200);
                responseInfo.put("gatewayStatus", gatewayStatus);
                responseInfo.put("rawResponseBodyLength", rawBody.length());
                responseInfo.put("retryAttempt", attempt);
                PayGlocalStructuredLog.response(responseInfo);

                Map<String, Object> responseDebug = PayGlocalStructuredLog.fields();
                responseDebug.put("rawResponseBody", PayGlocalLogMasker.truncate(PayGlocalLogMasker.maskPayload(rawBody), 8192));
                PayGlocalStructuredLog.responseDebug(responseDebug);

                return response;
            } catch (RestClientResponseException ex) {
                lastError = ex;
                String reason = classifyHttpFailure(ex.getStatusCode().value());
                String body = ex.getResponseBodyAsString();

                Map<String, Object> responseInfo = PayGlocalStructuredLog.fields();
                responseInfo.put("operation", "status");
                responseInfo.put("endpoint", endpoint);
                responseInfo.put("statusId", statusId);
                responseInfo.put("httpStatus", ex.getStatusCode().value());
                responseInfo.put("failureReason", reason);
                responseInfo.put("retryAttempt", attempt);
                responseInfo.put("maxAttempts", maxAttempts);
                responseInfo.put("rawResponseBodyLength", body != null ? body.length() : 0);
                PayGlocalStructuredLog.response(responseInfo);

                Map<String, Object> responseDebug = PayGlocalStructuredLog.fields();
                responseDebug.put("rawResponseBody", PayGlocalLogMasker.truncate(PayGlocalLogMasker.maskPayload(body), 8192));
                PayGlocalStructuredLog.responseDebug(responseDebug);

                if (!isRetryable(ex.getStatusCode().value()) || attempt >= maxAttempts) {
                    PayGlocalStructuredLog.error(
                            "PayGlocal status HTTP failure",
                            ex,
                            Map.of(
                                    "statusId", statusId,
                                    "httpStatus", ex.getStatusCode().value(),
                                    "reason", reason,
                                    "retryAttempt", attempt));
                    throw new PayGlocalApiException(
                            reason + ": PayGlocal status " + ex.getStatusCode() + " — "
                                    + truncate(body, 300),
                            ex);
                }
                logRetry(statusId, attempt, maxAttempts, reason);
                sleepBackoff(attempt);
            } catch (PayGlocalApiException ex) {
                throw ex;
            } catch (ResourceAccessException ex) {
                lastError = ex;
                String reason = isTimeout(ex) ? "TIMEOUT" : "NETWORK_ERROR";
                if (attempt >= maxAttempts) {
                    PayGlocalStructuredLog.error(
                            "PayGlocal status network failure",
                            ex,
                            Map.of("statusId", statusId, "reason", reason, "retryAttempt", attempt));
                    throw new PayGlocalApiException(reason + ": PayGlocal status call failed", ex);
                }
                logRetry(statusId, attempt, maxAttempts, reason);
                sleepBackoff(attempt);
            } catch (Exception ex) {
                lastError = ex;
                if (attempt >= maxAttempts) {
                    PayGlocalStructuredLog.error(
                            "PayGlocal status call failed",
                            ex,
                            Map.of("statusId", statusId, "retryAttempt", attempt));
                    throw new PayGlocalApiException("UNKNOWN: PayGlocal status call failed", ex);
                }
                logRetry(statusId, attempt, maxAttempts, "UNKNOWN");
                sleepBackoff(attempt);
            }
        }

        PayGlocalStructuredLog.error(
                "PayGlocal status failed after retries",
                lastError,
                Map.of("statusId", statusId, "maxAttempts", maxAttempts));
        throw new PayGlocalApiException("UNKNOWN: PayGlocal status failed after retries", lastError);
    }

    private static void logRetry(String statusId, int attempt, int maxAttempts, String reason) {
        Map<String, Object> fields = PayGlocalStructuredLog.fields();
        fields.put("operation", "status");
        fields.put("statusId", statusId);
        fields.put("retryAttempt", attempt);
        fields.put("maxAttempts", maxAttempts);
        fields.put("nextAction", "retry");
        fields.put("reason", reason);
        PayGlocalStructuredLog.request(fields);
    }

    private static String classifyHttpFailure(int httpStatus) {
        if (httpStatus == 401 || httpStatus == 403) {
            return "AUTH_FAILURE";
        }
        if (httpStatus == 404) {
            return "PAYMENT_NOT_FOUND";
        }
        if (httpStatus == 408 || httpStatus == 429) {
            return "TIMEOUT";
        }
        if (httpStatus >= 500) {
            return "GATEWAY_ERROR";
        }
        return "HTTP_ERROR";
    }

    private static boolean isTimeout(Throwable ex) {
        Throwable cur = ex;
        while (cur != null) {
            if (cur instanceof SocketTimeoutException) {
                return true;
            }
            cur = cur.getCause();
        }
        return false;
    }

    private static boolean isRetryable(int httpStatus) {
        return httpStatus >= 500 || httpStatus == 429 || httpStatus == 408;
    }

    private static void sleepBackoff(int attempt) {
        try {
            Thread.sleep(250L * attempt);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max);
    }
}
