package com.aarah.backend.payment.controller;

import com.aarah.backend.checkout.config.CheckoutProperties;
import com.aarah.backend.payment.payglocal.logging.PayGlocalCorrelation;
import com.aarah.backend.payment.payglocal.logging.PayGlocalLogMasker;
import com.aarah.backend.payment.payglocal.logging.PayGlocalStructuredLog;
import com.aarah.backend.payment.payglocal.service.PayGlocalGatewayService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/payment/payglocal")
public class PayGlocalWebhookController {

    private final PayGlocalGatewayService payGlocalGatewayService;
    private final CheckoutProperties checkoutProperties;

    public PayGlocalWebhookController(PayGlocalGatewayService payGlocalGatewayService,
                                        CheckoutProperties checkoutProperties) {
        this.payGlocalGatewayService = payGlocalGatewayService;
        this.checkoutProperties = checkoutProperties;
    }

    @PostMapping("/webhook")
    public ResponseEntity<Map<String, String>> webhook(
            @RequestBody(required = false) String rawBody,
            @RequestHeader(value = "x-gl-webhook-secret", required = false) String webhookSecret) {
        String correlationId = PayGlocalCorrelation.newCorrelationId();
        PayGlocalCorrelation.bind(correlationId, null, null);

        boolean signatureOk = isAuthorized(webhookSecret);
        Map<String, Object> authLog = PayGlocalStructuredLog.fields();
        authLog.put("operation", "webhook-signature-verification");
        authLog.put("correlationId", correlationId);
        authLog.put("signatureVerificationResult", signatureOk ? "PASS" : "FAIL");
        authLog.put("secretHeaderPresent", webhookSecret != null && !webhookSecret.isBlank());
        PayGlocalStructuredLog.callback(authLog);

        if (!signatureOk) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("status", "unauthorized"));
        }

        try {
            Map<String, Object> payloadInfo = PayGlocalStructuredLog.fields();
            payloadInfo.put("operation", "webhook-payload");
            payloadInfo.put("payloadLength", rawBody != null ? rawBody.length() : 0);
            PayGlocalStructuredLog.callback(payloadInfo);

            Map<String, Object> payloadDebug = PayGlocalStructuredLog.fields();
            payloadDebug.put("webhookPayload", PayGlocalLogMasker.maskPayload(rawBody));
            PayGlocalStructuredLog.callbackDebug(payloadDebug);

            payGlocalGatewayService.handleWebhookPayload(rawBody);
            return ResponseEntity.ok(Map.of("status", "ok"));
        } catch (Exception ex) {
            PayGlocalStructuredLog.error("PayGlocal webhook processing failed", ex, Map.of("correlationId", correlationId));
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("status", "error"));
        } finally {
            PayGlocalCorrelation.clear();
        }
    }

    private boolean isAuthorized(String providedSecret) {
        String configured = checkoutProperties.getPayglocalWebhookSecret();
        if (configured == null || configured.isBlank()) {
            Map<String, Object> devOnly = PayGlocalStructuredLog.fields();
            devOnly.put("operation", "webhook-auth");
            devOnly.put("signatureVerificationResult", "PASS_DEV_NO_SECRET_CONFIGURED");
            PayGlocalStructuredLog.callback(devOnly);
            return true;
        }
        return configured.equals(providedSecret);
    }
}
