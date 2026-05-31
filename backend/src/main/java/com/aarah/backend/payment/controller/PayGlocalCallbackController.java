package com.aarah.backend.payment.controller;

import com.aarah.backend.payment.payglocal.PayGlocalCallbackParser;
import com.aarah.backend.payment.payglocal.config.PayGlocalProperties;
import com.aarah.backend.payment.payglocal.dto.PayGlocalCallbackHandleResult;
import com.aarah.backend.payment.payglocal.logging.PayGlocalCorrelation;
import com.aarah.backend.payment.payglocal.logging.PayGlocalLogMasker;
import com.aarah.backend.payment.payglocal.logging.PayGlocalStructuredLog;
import com.aarah.backend.payment.payglocal.service.PayGlocalGatewayService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Enumeration;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * PayGlocal server callback (form POST / JSON). Confirms payments via Status API — never trusts callback alone.
 */
@RestController
@RequestMapping("/api/payment/payglocal")
public class PayGlocalCallbackController {

    private final PayGlocalGatewayService payGlocalGatewayService;
    private final PayGlocalProperties payGlocalProperties;

    public PayGlocalCallbackController(PayGlocalGatewayService payGlocalGatewayService,
                                       PayGlocalProperties payGlocalProperties) {
        this.payGlocalGatewayService = payGlocalGatewayService;
        this.payGlocalProperties = payGlocalProperties;
    }

    @PostMapping(value = "/callback", consumes = {
            MediaType.APPLICATION_JSON_VALUE,
            MediaType.APPLICATION_FORM_URLENCODED_VALUE,
            MediaType.TEXT_PLAIN_VALUE,
            MediaType.ALL_VALUE
    })
    public ResponseEntity<?> callback(
            @RequestBody(required = false) String rawBody,
            HttpServletRequest request) {
        String correlationId = PayGlocalCorrelation.newCorrelationId();
        PayGlocalCorrelation.bind(correlationId, null, null);
        try {
            return handleCallback(rawBody, request, correlationId);
        } finally {
            PayGlocalCorrelation.clear();
        }
    }

    private ResponseEntity<?> handleCallback(String rawBody, HttpServletRequest request, String correlationId) {
        String contentType = request.getContentType();
        String userAgent = request.getHeader("User-Agent");
        boolean browserOrigin = isBrowserRequest(request);
        String originLabel = browserOrigin ? "browser" : "server";
        Map<String, String> headers = summarizeHeaders(request);

        Map<String, Object> inbound = PayGlocalStructuredLog.fields();
        inbound.put("operation", "callback-inbound");
        inbound.put("correlationId", correlationId);
        inbound.put("origin", originLabel);
        inbound.put("contentType", contentType);
        inbound.put("userAgent", truncate(userAgent, 120));
        inbound.put("contentLength", request.getContentLengthLong());
        inbound.put("merchantCallbackUrl", payGlocalProperties.getMerchantCallbackUrl());
        inbound.put("merchantReturnUrl", payGlocalProperties.getMerchantReturnUrl());
        inbound.put("callbackHeaders", PayGlocalLogMasker.maskHeaders(headers));
        PayGlocalStructuredLog.callback(inbound);

        Map<String, Object> headerDebug = PayGlocalStructuredLog.fields();
        headerDebug.put("callbackHeadersFull", PayGlocalLogMasker.maskHeaders(headers));
        PayGlocalStructuredLog.callbackDebug(headerDebug);

        try {
            String payload = rawBody;
            if (payload == null || payload.isBlank()) {
                payload = StreamUtils.copyToString(request.getInputStream(), StandardCharsets.UTF_8);
            }

            if (payload == null || payload.isBlank()) {
                Map<String, Object> empty = PayGlocalStructuredLog.fields();
                empty.put("operation", "callback-empty-body");
                empty.put("origin", originLabel);
                PayGlocalStructuredLog.callback(empty);
                return ResponseEntity.ok(Map.of("status", "ignored", "reason", "empty_body"));
            }

            Map<String, Object> payloadInfo = PayGlocalStructuredLog.fields();
            payloadInfo.put("operation", "callback-payload");
            payloadInfo.put("origin", originLabel);
            payloadInfo.put("payloadLength", payload.length());
            PayGlocalStructuredLog.callback(payloadInfo);

            Map<String, Object> payloadDebug = PayGlocalStructuredLog.fields();
            payloadDebug.put("webhookCallbackPayload", PayGlocalLogMasker.maskPayload(payload));
            PayGlocalStructuredLog.callbackDebug(payloadDebug);

            PayGlocalCallbackHandleResult result = payGlocalGatewayService.handleCallback(payload);
            var parsed = result.getParsed();
            if (parsed.merchantTxnId != null) {
                PayGlocalCorrelation.bindMerchantTxnId(parsed.merchantTxnId);
            }

            Map<String, Object> handled = PayGlocalStructuredLog.fields();
            handled.put("operation", "callback-handled");
            handled.put("origin", originLabel);
            handled.put("duplicate", result.isDuplicateEvent());
            handled.put("txnFound", result.isTransactionFound());
            handled.put("verifyTriggered", result.isVerifyTriggered());
            handled.put("terminal", result.isTerminalApplied());
            handled.put("verifyOutcome", result.getVerifyOutcome());
            handled.put("statusApiVerification", "triggered");
            handled.put("gid", parsed.gid);
            handled.put("merchantTxnId", parsed.merchantTxnId);
            handled.put("gatewayStatus", parsed.status);
            PayGlocalStructuredLog.callback(handled);

            if (browserOrigin) {
                String returnUrl = buildReturnUrl(parsed);
                if (returnUrl != null) {
                    Map<String, Object> redirect = PayGlocalStructuredLog.fields();
                    redirect.put("operation", "callback-browser-redirect");
                    redirect.put("returnUrl", returnUrl);
                    PayGlocalStructuredLog.callback(redirect);
                    return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(returnUrl)).build();
                }
            }
            return ResponseEntity.ok(Map.of(
                    "status", "ok",
                    "outcome", result.getVerifyOutcome() != null ? result.getVerifyOutcome() : "UNKNOWN"));
        } catch (Exception ex) {
            PayGlocalStructuredLog.error(
                    "PayGlocal callback processing failed — returning 200 to avoid gateway retries",
                    ex,
                    Map.of("origin", originLabel, "correlationId", correlationId));
            return ResponseEntity.ok(Map.of("status", "accepted"));
        }
    }

    private static Map<String, String> summarizeHeaders(HttpServletRequest request) {
        Enumeration<String> names = request.getHeaderNames();
        if (names == null) {
            return Collections.emptyMap();
        }
        return Collections.list(names).stream()
                .collect(Collectors.toMap(
                        h -> h,
                        h -> truncate(request.getHeader(h), 80),
                        (a, b) -> a));
    }

    private boolean isBrowserRequest(HttpServletRequest request) {
        String accept = request.getHeader("Accept");
        if (accept != null && accept.contains("text/html")) {
            return true;
        }
        String contentType = request.getContentType();
        return contentType != null && contentType.contains(MediaType.APPLICATION_FORM_URLENCODED_VALUE);
    }

    private String buildReturnUrl(PayGlocalCallbackParser.ParsedCallback parsed) {
        String base = payGlocalProperties.getMerchantReturnUrl();
        if (base == null || base.isBlank()) {
            return null;
        }
        String ref = parsed.merchantTxnId;
        if (ref == null || ref.isBlank()) {
            return base;
        }
        String separator = base.contains("?") ? "&" : "?";
        return base + separator + "reference=" + java.net.URLEncoder.encode(ref, StandardCharsets.UTF_8);
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max);
    }
}
