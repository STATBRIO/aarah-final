package com.aarah.backend.payment.payglocal.service;

import com.aarah.backend.checkout.entity.CheckoutSession;
import com.aarah.backend.checkout.service.CheckoutSessionService;
import com.aarah.backend.exception.BadRequestException;
import com.aarah.backend.order.entity.Order;
import com.aarah.backend.order.enums.PaymentStatus;
import com.aarah.backend.payment.dto.PaymentResponse;
import com.aarah.backend.payment.entity.PaymentTransaction;
import com.aarah.backend.payment.payglocal.PayGlocalAuthMode;
import com.aarah.backend.payment.payglocal.PayGlocalInitiateAuditEnvelope;
import com.aarah.backend.payment.payglocal.PayGlocalInitiateResponseValidator;
import com.aarah.backend.payment.payglocal.PayGlocalInitiateValidationPolicy;
import com.aarah.backend.payment.payglocal.PayGlocalPayloadMapper;
import com.aarah.backend.payment.payglocal.PayGlocalPaymentStatus;
import com.aarah.backend.payment.payglocal.PayGlocalPublicUrlResolver;
import com.aarah.backend.payment.payglocal.PayGlocalSetupDiagnostics;
import com.aarah.backend.payment.payglocal.client.PayGlocalApiClient;
import com.aarah.backend.payment.payglocal.client.PayGlocalApiException;
import com.aarah.backend.payment.payglocal.client.PayGlocalStatusClient;
import com.aarah.backend.payment.payglocal.config.PayGlocalProperties;
import com.aarah.backend.payment.payglocal.crypto.PayGlocalCryptoService;
import com.aarah.backend.payment.payglocal.dto.PayGlocalInitiateCallResult;
import com.aarah.backend.payment.payglocal.dto.PayGlocalInitiatePayload;
import com.aarah.backend.payment.payglocal.dto.PayGlocalInitiateResponse;
import com.aarah.backend.payment.payglocal.dto.PayGlocalStatusResponse;
import com.aarah.backend.payment.payglocal.logging.PayGlocalCorrelation;
import com.aarah.backend.payment.payglocal.logging.PayGlocalJoseMetadata;
import com.aarah.backend.payment.payglocal.logging.PayGlocalLogMasker;
import com.aarah.backend.payment.payglocal.logging.PayGlocalStructuredLog;
import com.aarah.backend.payment.repository.PaymentTransactionRepository;
import com.aarah.backend.user.entity.User;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Service
public class PayGlocalPaymentService {

    private static final String GATEWAY_PAYGLOCAL = "PAYGLOCAL";
    private static final String TXN_STATUS_INITIATED = "INITIATED";
    private static final String TXN_STATUS_INITIATE_FAILED = "INITIATE_FAILED";

    private final PayGlocalProperties properties;
    private final PayGlocalPayloadMapper payloadMapper;
    private final PayGlocalCryptoService cryptoService;
    private final PayGlocalApiClient apiClient;
    private final PayGlocalStatusClient statusClient;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final CheckoutSessionService checkoutSessionService;
    private final ObjectMapper objectMapper;
    private final PayGlocalInitiateValidationPolicy validationPolicy;
    private final PayGlocalPublicUrlResolver urlResolver;
    private final PayGlocalSetupDiagnostics setupDiagnostics;

    public PayGlocalPaymentService(PayGlocalProperties properties,
                                   PayGlocalPayloadMapper payloadMapper,
                                   PayGlocalCryptoService cryptoService,
                                   PayGlocalApiClient apiClient,
                                   PayGlocalStatusClient statusClient,
                                   PaymentTransactionRepository paymentTransactionRepository,
                                   CheckoutSessionService checkoutSessionService,
                                   ObjectMapper objectMapper,
                                   PayGlocalInitiateValidationPolicy validationPolicy,
                                   PayGlocalPublicUrlResolver urlResolver,
                                   PayGlocalSetupDiagnostics setupDiagnostics) {
        this.properties = properties;
        this.payloadMapper = payloadMapper;
        this.cryptoService = cryptoService;
        this.apiClient = apiClient;
        this.statusClient = statusClient;
        this.paymentTransactionRepository = paymentTransactionRepository;
        this.checkoutSessionService = checkoutSessionService;
        this.objectMapper = objectMapper;
        this.validationPolicy = validationPolicy;
        this.urlResolver = urlResolver;
        this.setupDiagnostics = setupDiagnostics;
    }

    public com.aarah.backend.payment.dto.PaymentSetupDiagnosticsResponse setupSnapshot() {
        return setupDiagnostics.snapshot();
    }

    @Transactional
    public PaymentResponse initiateCheckoutSession(CheckoutSession session, User user) {
        checkoutSessionService.markPaymentPending(session);
        return initiateInternal(
                null,
                session.getSessionId(),
                session.getSessionId(),
                session.getTotalAmount(),
                payloadMapper.toInitiatePayload(session, user));
    }

    @Transactional
    public PaymentResponse initiate(Order order, User user) {
        if (!properties.isEnabled()) {
            throw new BadRequestException("PayGlocal payments are disabled");
        }
        validateConfiguration();
        return initiateInternal(
                order.getId(),
                null,
                order.getOrderNumber(),
                order.getTotalAmount(),
                payloadMapper.toInitiatePayload(order, user));
    }

    private PaymentResponse initiateInternal(Long orderId,
                                             String checkoutSessionId,
                                             String merchantTxnId,
                                             java.math.BigDecimal amount,
                                             PayGlocalInitiatePayload payload) {
        String correlationId = PayGlocalCorrelation.newCorrelationId();
        PayGlocalCorrelation.bind(correlationId, merchantTxnId, orderId);
        try {
            return initiateInternalWithCorrelation(orderId, checkoutSessionId, merchantTxnId, amount, payload);
        } finally {
            PayGlocalCorrelation.clear();
        }
    }

    private PaymentResponse initiateInternalWithCorrelation(Long orderId,
                                                            String checkoutSessionId,
                                                            String merchantTxnId,
                                                            java.math.BigDecimal amount,
                                                            PayGlocalInitiatePayload payload) {
        validateConfiguration();

        PayGlocalAuthMode authMode = properties.resolvedAuthMode();
        String browserReturn = urlResolver.resolveMerchantBrowserReturnUrl();
        String backendCallback = properties.getMerchantCallbackUrl();

        Map<String, Object> prep = PayGlocalStructuredLog.fields();
        prep.put("operation", "initiate-prep");
        prep.put("correlationId", PayGlocalCorrelation.correlationId());
        prep.put("merchantTxnId", merchantTxnId);
        prep.put("orderId", orderId);
        prep.put("authMode", authMode.getConfigValue());
        prep.put("baseUrl", properties.getBaseUrl());
        prep.put("endpoint", properties.initiateUrl());
        prep.put("merchantReturnUrl", browserReturn);
        prep.put("merchantCallbackUrl", backendCallback);
        prep.put("strictValidation", validationPolicy.isStrictValidation());
        PayGlocalStructuredLog.request(prep);

        String jsonPayload;
        try {
            jsonPayload = objectMapper.writeValueAsString(payload);
        } catch (Exception e) {
            PayGlocalStructuredLog.error("Failed to build PayGlocal payment payload", e, Map.of("merchantTxnId", merchantTxnId));
            throw new BadRequestException("Failed to build PayGlocal payment payload");
        }

        Map<String, Object> plaintextDebug = PayGlocalStructuredLog.fields();
        plaintextDebug.put("rawPayloadBeforeEncryption", PayGlocalLogMasker.maskPayload(jsonPayload));
        PayGlocalStructuredLog.requestDebug(plaintextDebug);

        String requestBody;
        String jwsToken = null;
        if (authMode == PayGlocalAuthMode.JWE) {
            try {
                requestBody = cryptoService.encryptPayload(jsonPayload);
                jwsToken = cryptoService.signExternalToken(requestBody);
                Map<String, Object> cryptoMeta = PayGlocalStructuredLog.fields();
                cryptoMeta.putAll(PayGlocalJoseMetadata.fromJweCompact(requestBody));
                cryptoMeta.putAll(PayGlocalJoseMetadata.fromJwsCompact(jwsToken));
                PayGlocalStructuredLog.request(cryptoMeta);
            } catch (IllegalStateException e) {
                PayGlocalStructuredLog.error("PayGlocal keys misconfigured", e, Map.of("merchantTxnId", merchantTxnId));
                throw new BadRequestException("PayGlocal keys are not configured correctly");
            }
        } else {
            requestBody = jsonPayload;
        }

        LocalDateTime now = LocalDateTime.now();
        PaymentTransaction txn = new PaymentTransaction();
        txn.setOrderId(orderId);
        txn.setCheckoutSessionId(checkoutSessionId);
        txn.setMerchantTxnId(merchantTxnId);
        txn.setMerchantUniqueId(UUID.randomUUID().toString());
        txn.setGateway(GATEWAY_PAYGLOCAL);
        txn.setAmount(amount);
        txn.setCurrency("INR");
        txn.setStatus(TXN_STATUS_INITIATED);
        txn.setReconciliationAttempts(0);
        txn.setCreatedAt(now);
        txn.setUpdatedAt(now);
        paymentTransactionRepository.save(txn);

        PayGlocalInitiateCallResult callResult;
        try {
            callResult = apiClient.initiatePayment(requestBody, jwsToken, authMode);
        } catch (PayGlocalApiException e) {
            PayGlocalStructuredLog.error(
                    "PayGlocal initiate HTTP/client failure",
                    e,
                    Map.of("merchantTxnId", merchantTxnId, "authMode", authMode.getConfigValue()));
            persistFailedInitiate(txn, authMode, null, e.getMessage());
            throw new BadRequestException("Payment gateway unavailable. Please try again.");
        }

        PayGlocalInitiateResponse gatewayResponse = callResult.getResponse();
        logInitiateGatewayBody(merchantTxnId, authMode.getConfigValue(), callResult.getRawBody());

        PayGlocalInitiateResponseValidator.ValidationResult validation =
                PayGlocalInitiateResponseValidator.validate(
                        gatewayResponse,
                        merchantTxnId,
                        browserReturn,
                        authMode.getConfigValue(),
                        validationPolicy);

        String auditJson = PayGlocalInitiateAuditEnvelope.build(
                objectMapper,
                authMode.getConfigValue(),
                callResult.getHttpStatus(),
                callResult.getResponseHeaders(),
                callResult.getRawBody(),
                validation,
                payload.getMerchantCallbackURL());

        txn.setRawInitiateResponse(auditJson);
        if (gatewayResponse != null) {
            txn.setGatewayTransactionId(gatewayResponse.getGid());
            txn.setReasonCode(gatewayResponse.getReasonCode());
            txn.setGatewayStatus(gatewayResponse.getStatus());
            txn.setDetailedMessage(gatewayResponse.getMessage());
        }
        txn.setUpdatedAt(LocalDateTime.now());

        if (!validation.success()) {
            txn.setStatus(TXN_STATUS_INITIATE_FAILED);
            paymentTransactionRepository.save(txn);
            PayGlocalStructuredLog.error(
                    "PayGlocal initiate rejected",
                    Map.of(
                            "merchantTxnId", merchantTxnId,
                            "authMode", authMode.getConfigValue(),
                            "decision", validation.decision(),
                            "reasonCode", gatewayResponse != null ? gatewayResponse.getReasonCode() : null,
                            "gatewayStatus", gatewayResponse != null ? gatewayResponse.getStatus() : null,
                            "message", gatewayResponse != null ? gatewayResponse.getMessage() : null,
                            "failureCode", validation.failureCode()));
            throw new BadRequestException(
                    userFacingInitiateError(validation.failureCode(), validation.failureMessage()));
        }

        paymentTransactionRepository.save(txn);

        String redirectUrl = validation.redirectUrl();
        logHostedCheckoutDiagnostics(merchantTxnId, redirectUrl, gatewayResponse, authMode);
        probeGatewayStatusAfterInitiate(merchantTxnId, validation.gid(), gatewayResponse);
        Map<String, Object> success = PayGlocalStructuredLog.fields();
        success.put("operation", "initiate-complete");
        success.put("merchantTxnId", merchantTxnId);
        success.put("paymentUrlHost", PayGlocalInitiateResponseValidator.analyzeRedirectUrl(redirectUrl, browserReturn).host());
        success.put("merchantReturnUrl", browserReturn);
        success.put("browserReturnLocalhost", urlResolver.isLocalhostUrl(browserReturn));
        success.put("gid", validation.gid());
        PayGlocalStructuredLog.response(success);

        PaymentResponse response = new PaymentResponse();
        response.setOrderNumber(merchantTxnId);
        response.setPaymentStatus(PaymentStatus.PENDING.name());
        response.setPaymentUrl(redirectUrl);
        response.setGid(validation.gid());
        return response;
    }

    private void probeGatewayStatusAfterInitiate(String merchantTxnId,
                                                 String gid,
                                                 PayGlocalInitiateResponse gatewayResponse) {
        if (gid == null || gid.isBlank()) {
            return;
        }
        if (properties.getApiKey() == null || properties.getApiKey().isBlank()) {
            Map<String, Object> skip = PayGlocalStructuredLog.fields();
            skip.put("operation", "post-initiate-status-probe");
            skip.put("skipped", true);
            skip.put("reason", "no_api_key");
            skip.put("merchantTxnId", merchantTxnId);
            PayGlocalStructuredLog.response(skip);
            return;
        }
        try {
            PayGlocalStatusResponse status = statusClient.fetchStatus(gid);
            String effectiveStatus = status.effectiveGatewayStatus();
            PayGlocalPaymentStatus category = PayGlocalPaymentStatus.classify(
                    effectiveStatus,
                    status.effectiveReasonCode());
            Map<String, Object> probe = PayGlocalStructuredLog.fields();
            probe.put("operation", "post-initiate-status-probe");
            probe.put("merchantTxnId", merchantTxnId);
            probe.put("gid", gid);
            probe.put("initiateReasonCode", gatewayResponse.getReasonCode());
            probe.put("gatewayStatus", effectiveStatus);
            probe.put("category", category);
            PayGlocalStructuredLog.response(probe);
            if (category == PayGlocalPaymentStatus.FAILURE) {
                PayGlocalStructuredLog.error(
                        "Hosted checkout session likely invalidated — Status API FAILURE",
                        Map.of("merchantTxnId", merchantTxnId, "gid", gid));
            }
        } catch (PayGlocalApiException ex) {
            PayGlocalStructuredLog.error(
                    "Post-initiate status probe failed",
                    ex,
                    Map.of("merchantTxnId", merchantTxnId, "gid", gid));
        }
    }

    private void logHostedCheckoutDiagnostics(String merchantTxnId,
                                              String redirectUrl,
                                              PayGlocalInitiateResponse gatewayResponse,
                                              PayGlocalAuthMode authMode) {
        PayGlocalInitiateResponseValidator.RedirectDiagnostics diag =
                PayGlocalInitiateResponseValidator.analyzeRedirectUrl(
                        redirectUrl, urlResolver.resolveMerchantBrowserReturnUrl());

        Map<String, Object> hosted = PayGlocalStructuredLog.fields();
        hosted.put("operation", "hosted-checkout-url");
        hosted.put("authMode", authMode.getConfigValue());
        hosted.put("merchantTxnId", merchantTxnId);
        hosted.put("paymentUrlHost", diag.host());
        hosted.put("payflowUi", diag.containsPayflowUi());
        hosted.put("gatewayStatus", gatewayResponse.getStatus());
        hosted.put("reasonCode", gatewayResponse.getReasonCode());
        hosted.put("gid", gatewayResponse.getGid());
        PayGlocalStructuredLog.response(hosted);

        if (!diag.containsPayflowUi()) {
            PayGlocalStructuredLog.error(
                    "Hosted checkout URL is not payflow-ui",
                    Map.of("authMode", authMode.getConfigValue(), "merchantTxnId", merchantTxnId, "host", diag.host()));
        }

        if (diag.chainsToMerchantReturn()) {
            PayGlocalStructuredLog.error(
                    "Redirect URL chains to merchant return — session likely invalidated",
                    Map.of("authMode", authMode.getConfigValue(), "merchantTxnId", merchantTxnId));
        }
    }

    private void persistFailedInitiate(PaymentTransaction txn,
                                       PayGlocalAuthMode authMode,
                                       PayGlocalInitiateCallResult callResult,
                                       String errorMessage) {
        txn.setStatus(TXN_STATUS_INITIATE_FAILED);
        txn.setUpdatedAt(LocalDateTime.now());
        if (callResult != null) {
            String auditJson = PayGlocalInitiateAuditEnvelope.build(
                    objectMapper,
                    authMode.getConfigValue(),
                    callResult.getHttpStatus(),
                    callResult.getResponseHeaders(),
                    callResult.getRawBody(),
                    PayGlocalInitiateResponseValidator.ValidationResult.failure("HTTP_ERROR", errorMessage));
            txn.setRawInitiateResponse(auditJson);
            if (callResult.getResponse() != null) {
                txn.setGatewayTransactionId(callResult.getResponse().getGid());
                txn.setReasonCode(callResult.getResponse().getReasonCode());
                txn.setGatewayStatus(callResult.getResponse().getStatus());
            }
        } else {
            txn.setRawInitiateResponse("{\"error\":\"" + errorMessage.replace("\"", "'") + "\"}");
        }
        paymentTransactionRepository.save(txn);
    }

    private static void logInitiateGatewayBody(String merchantTxnId, String authMode, String rawBody) {
        Map<String, Object> info = PayGlocalStructuredLog.fields();
        info.put("operation", "initiate-gateway-body");
        info.put("merchantTxnId", merchantTxnId);
        info.put("authMode", authMode);
        info.put("rawResponseBodyLength", rawBody != null ? rawBody.length() : 0);
        PayGlocalStructuredLog.response(info);
        if (rawBody != null && !rawBody.isBlank()) {
            Map<String, Object> debug = PayGlocalStructuredLog.fields();
            debug.put("rawResponseBody", PayGlocalLogMasker.truncate(PayGlocalLogMasker.maskPayload(rawBody), 8192));
            PayGlocalStructuredLog.responseDebug(debug);
        }
    }

    private static String userFacingInitiateError(String failureCode, String failureMessage) {
        if (failureMessage != null && !failureMessage.isBlank()) {
            return "Payment could not be started: " + failureMessage;
        }
        if (failureCode != null && failureCode.startsWith("GL-")) {
            return "Payment could not be started (gateway code " + failureCode + "). Please try again or contact support.";
        }
        return "Payment could not be started. Please try again.";
    }

    private void validateConfiguration() {
        if (properties.getMerchantId() == null || properties.getMerchantId().isBlank()) {
            throw new BadRequestException("PayGlocal merchant ID is not configured");
        }
        String browserReturn = urlResolver.resolveMerchantBrowserReturnUrl();
        String returnLower = browserReturn.toLowerCase();
        if (returnLower.contains("/api/payment/payglocal/callback")) {
            throw new BadRequestException(
                    "PayGlocal merchant return URL must be the frontend /payment/return page, not the backend callback API");
        }
        PayGlocalAuthMode authMode = properties.resolvedAuthMode();
        if (authMode == PayGlocalAuthMode.API_KEY) {
            if (properties.getApiKey() == null || properties.getApiKey().isBlank()) {
                throw new BadRequestException(
                        "PayGlocal API key (payglocal.api-key) is required when payglocal.auth-mode=api-key");
            }
            return;
        }

        if (properties.getPublicKeyId() == null || properties.getPublicKeyId().isBlank()
                || properties.getPrivateKeyId() == null || properties.getPrivateKeyId().isBlank()) {
            throw new BadRequestException("PayGlocal key IDs are not configured (required for auth-mode=jwe)");
        }
    }
}
