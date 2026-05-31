package com.aarah.backend.payment.payglocal.client;

import com.aarah.backend.payment.payglocal.PayGlocalAuthMode;
import com.aarah.backend.payment.payglocal.PayGlocalInitiatePathValidator;
import com.aarah.backend.payment.payglocal.config.PayGlocalProperties;
import com.aarah.backend.payment.payglocal.dto.PayGlocalInitiateCallResult;
import com.aarah.backend.payment.payglocal.dto.PayGlocalInitiateResponse;
import com.aarah.backend.payment.payglocal.logging.PayGlocalJoseMetadata;
import com.aarah.backend.payment.payglocal.logging.PayGlocalLogMasker;
import com.aarah.backend.payment.payglocal.logging.PayGlocalStructuredLog;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * PayGlocal initiate API — supports JWE/JWS ({@link PayGlocalAuthMode#JWE}) and API-key PayCollect ({@link PayGlocalAuthMode#API_KEY}).
 */
@Component
public class PayGlocalApiClient {

    private static final String HEADER_TOKEN_EXTERNAL = "x-gl-token-external";
    private static final String HEADER_API_KEY = "x-gl-auth";

    private final PayGlocalProperties properties;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public PayGlocalApiClient(PayGlocalProperties properties, ObjectMapper objectMapper) {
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
     * Initiate payment using the configured auth strategy.
     *
     * @param requestBody JWE compact string (JWE mode) or plain JSON (API-key mode)
     * @param jwsToken    JWS for {@code x-gl-token-external} (JWE mode only; may be null for API-key)
     */
    public PayGlocalInitiateCallResult initiatePayment(String requestBody,
                                                       String jwsToken,
                                                       PayGlocalAuthMode authMode) {
        String path = normalizePath(properties.getInitiatePath());
        String initiateUrl = properties.initiateUrl();

        if (authMode == PayGlocalAuthMode.API_KEY) {
            return initiateWithApiKey(requestBody, path, initiateUrl);
        }
        return initiateWithJwe(requestBody, jwsToken, path, initiateUrl);
    }

    private PayGlocalInitiateCallResult initiateWithJwe(String jweBody, String jwsToken, String path, String initiateUrl) {
        if (jwsToken == null || jwsToken.isBlank()) {
            throw new PayGlocalApiException("JWE initiate requires JWS token — call signExternalToken first");
        }

        Map<String, String> outboundHeaders = new LinkedHashMap<>();
        outboundHeaders.put(HttpHeaders.CONTENT_TYPE, MediaType.TEXT_PLAIN_VALUE);
        outboundHeaders.put(HEADER_TOKEN_EXTERNAL, jwsToken);

        logInitiateRequest(initiateUrl, path, PayGlocalAuthMode.JWE.getConfigValue(), outboundHeaders, jweBody, jwsToken);

        try {
            return restClient.post()
                    .uri(path)
                    .contentType(MediaType.TEXT_PLAIN)
                    .header(HEADER_TOKEN_EXTERNAL, jwsToken)
                    .body(jweBody)
                    .exchange((request, response) -> toCallResult(response, PayGlocalAuthMode.JWE.getConfigValue(), initiateUrl));
        } catch (RestClientResponseException e) {
            return handleHttpError(e, PayGlocalAuthMode.JWE.getConfigValue(), initiateUrl);
        } catch (PayGlocalApiException e) {
            throw e;
        } catch (Exception e) {
            PayGlocalStructuredLog.error(
                    "PayGlocal JWE initiate call failed",
                    e,
                    Map.of("endpoint", initiateUrl, "authMode", PayGlocalAuthMode.JWE.getConfigValue()));
            throw new PayGlocalApiException("PayGlocal JWE initiate call failed", e);
        }
    }

    private PayGlocalInitiateCallResult initiateWithApiKey(String jsonPayload, String path, String initiateUrl) {
        String apiKey = properties.getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            throw new PayGlocalApiException("AUTH_MISSING: payglocal.api-key is required for auth-mode=api-key");
        }

        Map<String, String> outboundHeaders = new LinkedHashMap<>();
        outboundHeaders.put(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
        outboundHeaders.put(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE);
        outboundHeaders.put(HEADER_API_KEY, apiKey);

        logInitiateRequest(initiateUrl, path, PayGlocalAuthMode.API_KEY.getConfigValue(), outboundHeaders, jsonPayload, null);

        try {
            return restClient.post()
                    .uri(path)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .header(HEADER_API_KEY, apiKey)
                    .body(jsonPayload)
                    .exchange((request, response) -> toCallResult(response, PayGlocalAuthMode.API_KEY.getConfigValue(), initiateUrl));
        } catch (RestClientResponseException e) {
            return handleHttpError(e, PayGlocalAuthMode.API_KEY.getConfigValue(), initiateUrl);
        } catch (PayGlocalApiException e) {
            throw e;
        } catch (Exception e) {
            PayGlocalStructuredLog.error(
                    "PayGlocal API-key initiate call failed",
                    e,
                    Map.of("endpoint", initiateUrl, "authMode", PayGlocalAuthMode.API_KEY.getConfigValue()));
            throw new PayGlocalApiException("PayGlocal API-key initiate call failed", e);
        }
    }

    private void logInitiateRequest(String endpointUrl,
                                    String path,
                                    String authMode,
                                    Map<String, String> outboundHeaders,
                                    String requestBody,
                                    String jwsToken) {
        Map<String, Object> info = PayGlocalStructuredLog.fields();
        info.put("operation", "initiate");
        info.put("baseUrl", properties.getBaseUrl());
        info.put("endpoint", endpointUrl);
        info.put("path", path);
        info.put("authMode", authMode);
        info.put("merchantCallbackUrl", properties.getMerchantCallbackUrl());
        info.put("merchantReturnUrl", properties.getMerchantReturnUrl());
        info.put("requestHeaders", PayGlocalLogMasker.maskHeaders(outboundHeaders));
        info.put("outboundBody", PayGlocalLogMasker.maskJoseCompact(
                authMode.equals(PayGlocalAuthMode.JWE.getConfigValue()) ? requestBody : null));
        if (!authMode.equals(PayGlocalAuthMode.JWE.getConfigValue())) {
            info.put("outboundBodyLength", requestBody != null ? requestBody.length() : 0);
        }
        PayGlocalStructuredLog.request(info);

        Map<String, Object> debug = PayGlocalStructuredLog.fields();
        if (jwsToken != null) {
            debug.putAll(PayGlocalJoseMetadata.fromJwsCompact(jwsToken));
            debug.put("xGlTokenExternal", PayGlocalLogMasker.maskSecret(jwsToken));
        }
        if (requestBody != null) {
            if (authMode.equals(PayGlocalAuthMode.JWE.getConfigValue())) {
                debug.putAll(PayGlocalJoseMetadata.fromJweCompact(requestBody));
                debug.put("outboundRequestBody", PayGlocalLogMasker.maskJoseCompact(requestBody));
            } else {
                debug.put("outboundRequestBody", PayGlocalLogMasker.maskPayload(requestBody));
            }
        }
        PayGlocalStructuredLog.requestDebug(debug);
    }

    private PayGlocalInitiateCallResult toCallResult(
            org.springframework.http.client.ClientHttpResponse response,
            String authMode,
            String endpointUrl) throws java.io.IOException {
        int httpStatus = response.getStatusCode().value();
        HttpHeaders headers = HttpHeaders.readOnlyHttpHeaders(response.getHeaders());
        String rawBody = new String(response.getBody().readAllBytes());

        Map<String, Object> info = PayGlocalStructuredLog.fields();
        info.put("operation", "initiate");
        info.put("endpoint", endpointUrl);
        info.put("authMode", authMode);
        info.put("httpStatus", httpStatus);
        info.put("responseHeaders", PayGlocalLogMasker.maskHeaders(headers));
        info.put("rawResponseBodyLength", rawBody.length());
        PayGlocalStructuredLog.response(info);

        Map<String, Object> debug = PayGlocalStructuredLog.fields();
        debug.put("rawResponseBody", PayGlocalLogMasker.truncate(PayGlocalLogMasker.maskPayload(rawBody), 8192));
        PayGlocalStructuredLog.responseDebug(debug);

        if (rawBody.isBlank()) {
            throw new PayGlocalApiException("Empty response from PayGlocal initiate API (HTTP " + httpStatus + ")");
        }

        if (httpStatus < 200 || httpStatus >= 300) {
            throw new PayGlocalApiException(
                    "PayGlocal initiate failed: HTTP " + httpStatus + " — " + truncate(rawBody, 500));
        }

        PayGlocalInitiateResponse parsed = objectMapper.readValue(rawBody, PayGlocalInitiateResponse.class);
        return new PayGlocalInitiateCallResult(parsed, rawBody, httpStatus, headers, authMode);
    }

    private PayGlocalInitiateCallResult handleHttpError(RestClientResponseException e, String authMode, String endpointUrl) {
        String body = e.getResponseBodyAsString();
        Map<String, Object> info = PayGlocalStructuredLog.fields();
        info.put("operation", "initiate");
        info.put("endpoint", endpointUrl);
        info.put("authMode", authMode);
        info.put("httpStatus", e.getStatusCode().value());
        info.put("rawResponseBodyLength", body != null ? body.length() : 0);
        PayGlocalStructuredLog.response(info);

        Map<String, Object> debug = PayGlocalStructuredLog.fields();
        debug.put("rawResponseBody", PayGlocalLogMasker.truncate(PayGlocalLogMasker.maskPayload(body), 8192));
        PayGlocalStructuredLog.responseDebug(debug);

        try {
            if (body != null && !body.isBlank()) {
                PayGlocalInitiateResponse parsed = objectMapper.readValue(body, PayGlocalInitiateResponse.class);
                return new PayGlocalInitiateCallResult(
                        parsed,
                        body,
                        e.getStatusCode().value(),
                        new HttpHeaders(),
                        authMode);
            }
        } catch (Exception parseEx) {
            PayGlocalStructuredLog.error(
                    "PayGlocal initiate error body not JSON",
                    parseEx,
                    Map.of("authMode", authMode, "httpStatus", e.getStatusCode().value()));
        }
        PayGlocalStructuredLog.error(
                "PayGlocal initiate HTTP failure",
                e,
                Map.of("authMode", authMode, "httpStatus", e.getStatusCode().value(), "endpoint", endpointUrl));
        throw new PayGlocalApiException(
                "PayGlocal initiate failed: " + e.getStatusCode() + " — " + truncate(body, 300),
                e);
    }

    private String normalizePath(String path) {
        return PayGlocalInitiatePathValidator.normalize(path);
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max);
    }
}
