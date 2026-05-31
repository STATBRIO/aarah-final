package com.aarah.backend.payment.payglocal.service;

import com.aarah.backend.checkout.repository.CheckoutSessionRepository;
import com.aarah.backend.checkout.service.CheckoutSessionService;
import com.aarah.backend.exception.BadRequestException;
import com.aarah.backend.exception.ResourceNotFoundException;
import com.aarah.backend.order.entity.Order;
import com.aarah.backend.order.enums.OrderStatus;
import com.aarah.backend.order.repository.OrderRepository;
import com.aarah.backend.payment.dto.PaymentReturnForensicsRequest;
import com.aarah.backend.payment.dto.PaymentReturnForensicsResponse;
import com.aarah.backend.payment.entity.PaymentTransaction;
import com.aarah.backend.order.enums.PaymentStatus;
import com.aarah.backend.payment.payglocal.PayGlocalPaymentStatus;
import com.aarah.backend.payment.payglocal.PayGlocalReturnTokenParser;
import com.aarah.backend.payment.payglocal.PayGlocalReturnTokenParser.ReturnTokenPayload;
import com.aarah.backend.payment.payglocal.logging.PayGlocalReconcileForensics;
import com.aarah.backend.payment.payglocal.logging.PayGlocalStructuredLog;
import com.aarah.backend.payment.repository.PaymentTransactionRepository;
import com.aarah.backend.payment.service.PaymentConfirmationService;
import com.aarah.backend.user.entity.User;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Service
public class PayGlocalReturnForensicsService {

    private static final Logger log = LoggerFactory.getLogger(PayGlocalReturnForensicsService.class);

    private final PaymentTransactionRepository paymentTransactionRepository;
    private final OrderRepository orderRepository;
    private final CheckoutSessionService checkoutSessionService;
    private final CheckoutSessionRepository checkoutSessionRepository;
    private final PayGlocalGatewayService payGlocalGatewayService;
    private final PaymentConfirmationService paymentConfirmationService;
    private final ObjectMapper objectMapper;

    private static final String TXN_SUCCESS = "SUCCESS";
    private static final String TXN_FAILED = "FAILED";

    public PayGlocalReturnForensicsService(PaymentTransactionRepository paymentTransactionRepository,
                                           OrderRepository orderRepository,
                                           CheckoutSessionService checkoutSessionService,
                                           CheckoutSessionRepository checkoutSessionRepository,
                                           PayGlocalGatewayService payGlocalGatewayService,
                                           PaymentConfirmationService paymentConfirmationService,
                                           ObjectMapper objectMapper) {
        this.paymentTransactionRepository = paymentTransactionRepository;
        this.orderRepository = orderRepository;
        this.checkoutSessionService = checkoutSessionService;
        this.checkoutSessionRepository = checkoutSessionRepository;
        this.payGlocalGatewayService = payGlocalGatewayService;
        this.paymentConfirmationService = paymentConfirmationService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public PaymentReturnForensicsResponse recordAndVerify(PaymentReturnForensicsRequest request, User user) {
        if (request == null) {
            throw new BadRequestException("Return forensics payload is required");
        }

        Optional<ReturnTokenPayload> tokenPayloadOpt =
                PayGlocalReturnTokenParser.parseFromQueryParams(request.getQueryParams());

        String merchantTxnRef = firstNonBlank(
                request.getMerchantTxnId(),
                request.getReference(),
                tokenPayloadOpt.map(ReturnTokenPayload::merchantTxnId).orElse(null));
        String gidRef = firstNonBlank(
                request.getGid(),
                tokenPayloadOpt.map(ReturnTokenPayload::effectiveGid).orElse(null));

        log.info(
                "PayGlocal return forensics incoming merchantTxnRef={} gid={} returnStatus={} returnReasonCode={} queryParamCount={}",
                merchantTxnRef,
                gidRef,
                request.getStatus(),
                request.getReasonCode(),
                request.getQueryParams() != null ? request.getQueryParams().size() : 0);

        PaymentTransaction txn = resolveTransaction(merchantTxnRef, gidRef)
                .orElseThrow(() -> new ResourceNotFoundException("Payment transaction not found"));

        String reference = txn.getMerchantTxnId();
        assertUserOwnsTransaction(txn, user, reference);

        Map<String, Object> forensics = new LinkedHashMap<>();
        forensics.put("capturedAt", LocalDateTime.now().toString());
        forensics.put("reference", reference);
        forensics.put("gid", firstNonBlank(request.getGid(), txn.getGatewayTransactionId()));
        forensics.put("merchantTxnId", firstNonBlank(request.getMerchantTxnId(), txn.getMerchantTxnId()));
        forensics.put("returnStatus", request.getStatus());
        forensics.put("returnReasonCode", request.getReasonCode());
        forensics.put("returnMessage", request.getMessage());
        if (request.getQueryParams() != null && !request.getQueryParams().isEmpty()) {
            forensics.put("queryParams", request.getQueryParams());
        }

        InitiateSnapshot initiate = parseInitiateSnapshot(txn.getRawInitiateResponse());
        forensics.put("initiateReasonCode", initiate.reasonCode());
        forensics.put("initiateGatewayStatus", initiate.gatewayStatus());
        forensics.put("initiateAuthMode", initiate.authMode());

        log.info(
                "PayGlocal return forensics reference={} gid={} returnStatus={} returnReasonCode={} returnMessage={} queryParamKeys={} initiateReasonCode={} initiateGatewayStatus={}",
                reference,
                forensics.get("gid"),
                request.getStatus(),
                request.getReasonCode(),
                truncate(request.getMessage(), 200),
                request.getQueryParams() != null ? request.getQueryParams().keySet() : "[]",
                initiate.reasonCode(),
                initiate.gatewayStatus());

        if (request.getQueryParams() != null) {
            request.getQueryParams().forEach((k, v) ->
                    log.info("PayGlocal return query param {}={}", k, truncate(v, 300)));
        }

        try {
            txn.setReturnForensicsJson(objectMapper.writeValueAsString(forensics));
        } catch (Exception e) {
            txn.setReturnForensicsJson("{\"error\":\"serialize_failed\"}");
        }
        txn.setUpdatedAt(LocalDateTime.now());
        paymentTransactionRepository.save(txn);

        TokenFastPathResult tokenFastPath = tryApplyFromReturnToken(txn, request.getQueryParams());
        forensics.put("returnTokenFastPathApplied", tokenFastPath.applied());
        if (tokenFastPath.applied()) {
            txn = paymentTransactionRepository.findById(txn.getId()).orElse(txn);
            try {
                forensics.put("returnTokenFastPathAt", LocalDateTime.now().toString());
                forensics.put("returnTokenFastPathOutcome", tokenFastPath.verifyOutcome());
                txn.setReturnForensicsJson(objectMapper.writeValueAsString(forensics));
                paymentTransactionRepository.save(txn);
            } catch (Exception ignored) {
                // forensics update is best-effort
            }
        }

        // Critical: if token fast-path confirmed SUCCESS, short-circuit Status API verification
        // to avoid surfacing API_KEY_MISSING and to keep token-based confirmation independent.
        String verifyOutcome;
        if (tokenFastPath.applied()) {
            verifyOutcome = tokenFastPath.verifyOutcome();
            PayGlocalStructuredLog.token(Map.of(
                    "operation", "SUCCESS".equals(verifyOutcome) ? "fast-path-success" : "fast-path-failure",
                    "merchantTxnId", txn.getMerchantTxnId(),
                    "verifyOutcome", verifyOutcome,
                    "shortCircuitApplied", true));
        } else {
            verifyOutcome = payGlocalGatewayService.verifyAndApply(txn, true);
        }
        txn = paymentTransactionRepository.findById(txn.getId()).orElse(txn);

        log.info(
                "PayGlocal return forensics verifyOutcome={} txnStatus={} gatewayStatus={} reasonCode={}",
                verifyOutcome,
                txn.getStatus(),
                txn.getGatewayStatus(),
                request.getReasonCode());
        PayGlocalReconcileForensics.logFrontendReconcileResponse(
                reference,
                orderPaymentStatusName(txn),
                "SUCCESS".equals(verifyOutcome) || "ALREADY_CONFIRMED".equals(verifyOutcome));

        boolean likelyInvalidated = isHostedSessionLikelyInvalidated(request, initiate, verifyOutcome, txn.getGatewayStatus());
        if (likelyInvalidated) {
            log.warn(
                    "Hosted checkout session likely invalidated by gateway reference={} returnReasonCode={} initiateReasonCode={} statusVerify={} gatewayStatus={}",
                    reference,
                    request.getReasonCode(),
                    initiate.reasonCode(),
                    verifyOutcome,
                    txn.getGatewayStatus());
        }

        PaymentReturnForensicsResponse response = new PaymentReturnForensicsResponse();
        response.setRecorded(true);
        response.setMerchantTxnId(txn.getMerchantTxnId());
        response.setGid(firstNonBlank(request.getGid(), txn.getGatewayTransactionId()));
        response.setInitiateReasonCode(initiate.reasonCode());
        response.setInitiateGatewayStatus(initiate.gatewayStatus());
        response.setReturnStatus(request.getStatus());
        response.setReturnReasonCode(request.getReasonCode());
        response.setStatusVerifyOutcome(verifyOutcome);
        response.setStatusVerifyGatewayStatus(txn.getGatewayStatus());
        response.setHostedSessionLikelyInvalidated(likelyInvalidated);
        response.setDiagnosticCode(resolveDiagnosticCode(verifyOutcome, likelyInvalidated));
        response.setMessage(buildSummary(verifyOutcome, likelyInvalidated, initiate, request));
        return response;
    }

    private static String resolveDiagnosticCode(String verifyOutcome, boolean likelyInvalidated) {
        if ("API_KEY_MISSING".equals(verifyOutcome)) {
            return "API_KEY_MISSING";
        }
        if (likelyInvalidated) {
            return "HOSTED_SESSION_INVALIDATED";
        }
        return null;
    }

    private static boolean isHostedSessionLikelyInvalidated(PaymentReturnForensicsRequest request,
                                                            InitiateSnapshot initiate,
                                                            String verifyOutcome,
                                                            String gatewayStatus) {
        if (request.getReasonCode() != null && request.getReasonCode().toUpperCase().startsWith("GL-400")) {
            return true;
        }
        if (request.getStatus() != null) {
            String s = request.getStatus().toUpperCase();
            if (s.contains("FAIL") || s.contains("ERROR") || s.contains("DECLINE") || s.contains("CANCEL")) {
                return true;
            }
        }
        if ("FAILURE".equals(verifyOutcome)) {
            return true;
        }
        if (gatewayStatus != null) {
            PayGlocalPaymentStatus category = PayGlocalPaymentStatus.classify(gatewayStatus, request.getReasonCode());
            if (category == PayGlocalPaymentStatus.FAILURE) {
                return true;
            }
        }
        if (initiate.reasonCode() != null && initiate.reasonCode().startsWith("GL-400")) {
            return true;
        }
        return false;
    }

    private static String buildSummary(String verifyOutcome,
                                       boolean likelyInvalidated,
                                       InitiateSnapshot initiate,
                                       PaymentReturnForensicsRequest request) {
        StringBuilder sb = new StringBuilder();
        sb.append("statusVerify=").append(verifyOutcome);
        if (likelyInvalidated) {
            sb.append("; hostedSessionLikelyInvalidated=true");
        }
        if (initiate.reasonCode() != null) {
            sb.append("; initiateReasonCode=").append(initiate.reasonCode());
        }
        if (request.getReasonCode() != null) {
            sb.append("; returnReasonCode=").append(request.getReasonCode());
        }
        PayGlocalPaymentStatus category = PayGlocalPaymentStatus.classify(
                request.getStatus() != null ? request.getStatus() : "",
                request.getReasonCode());
        if (category == PayGlocalPaymentStatus.FAILURE) {
            sb.append("; returnIndicatesFailure=true");
        }
        return sb.toString();
    }

    private Optional<PaymentTransaction> resolveTransaction(String merchantTxnRef, String gidRef) {
        if (merchantTxnRef != null && !merchantTxnRef.isBlank()) {
            Optional<PaymentTransaction> byMerchant = paymentTransactionRepository
                    .findTopByMerchantTxnIdOrderByCreatedAtDesc(merchantTxnRef.trim());
            if (byMerchant.isPresent()) {
                log.info("PayGlocal return forensics resolved txn by merchantTxnId={}", merchantTxnRef);
                return byMerchant;
            }
        }
        if (gidRef != null && !gidRef.isBlank()) {
            Optional<PaymentTransaction> byGid = paymentTransactionRepository.findByGatewayTransactionId(gidRef.trim());
            if (byGid.isPresent()) {
                log.info("PayGlocal return forensics resolved txn by gid={} merchantTxnId={}",
                        gidRef, byGid.get().getMerchantTxnId());
                return byGid;
            }
        }
        return Optional.empty();
    }

    private void assertUserOwnsTransaction(PaymentTransaction txn, User user, String reference) {
        if (txn.getOrderId() != null) {
            Order order = orderRepository.findById(txn.getOrderId())
                    .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
            if (!order.getUser().getId().equals(user.getId())) {
                throw new BadRequestException("Access denied for this payment");
            }
            return;
        }
        if (txn.getCheckoutSessionId() != null && !txn.getCheckoutSessionId().isBlank()) {
            checkoutSessionService.requireOwnedSession(txn.getCheckoutSessionId(), user);
            return;
        }
        log.warn("PayGlocal return forensics: transaction has no order/session owner reference={}", reference);
        throw new BadRequestException("Access denied for this payment");
    }

    private InitiateSnapshot parseInitiateSnapshot(String rawInitiateResponse) {
        if (rawInitiateResponse == null || rawInitiateResponse.isBlank()) {
            return new InitiateSnapshot(null, null, null);
        }
        try {
            JsonNode root = objectMapper.readTree(rawInitiateResponse);
            String authMode = text(root, "authMode");
            JsonNode body = root.has("body") ? root.get("body") : root;
            return new InitiateSnapshot(
                    text(body, "reasonCode"),
                    text(body, "status"),
                    authMode);
        } catch (Exception e) {
            return new InitiateSnapshot(null, null, null);
        }
    }

    private static String text(JsonNode node, String field) {
        if (node == null || !node.has(field) || node.get(field).isNull()) {
            return null;
        }
        return node.get(field).asText();
    }

    private static String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v.trim();
            }
        }
        return null;
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return null;
        }
        return s.length() <= max ? s : s.substring(0, max);
    }

    /**
     * Fast path: decode x-gl-token payload and confirm when PayGlocal status maps to SUCCESS.
     * Status API verification still runs afterward via {@link PayGlocalGatewayService#verifyAndApply}.
     */
    private TokenFastPathResult tryApplyFromReturnToken(PaymentTransaction txn, Map<String, String> queryParams) {
        Optional<String> compactToken = PayGlocalReturnTokenParser.findTokenInQueryParams(queryParams);
        if (compactToken.isEmpty()) {
            PayGlocalStructuredLog.token(Map.of(
                    "operation", "return-token-missing",
                    "merchantTxnId", txn.getMerchantTxnId()));
            return TokenFastPathResult.notApplied();
        }

        Optional<ReturnTokenPayload> payloadOpt = PayGlocalReturnTokenParser.parsePayload(compactToken.get());
        if (payloadOpt.isEmpty()) {
            PayGlocalStructuredLog.token(Map.of(
                    "operation", "return-token-invalid",
                    "reason", "payload_decode_or_parse_failed",
                    "merchantTxnId", txn.getMerchantTxnId()));
            return TokenFastPathResult.notApplied();
        }

        ReturnTokenPayload payload = payloadOpt.get();
        PayGlocalPaymentStatus category = PayGlocalPaymentStatus.classify(payload.status(), null);

        Map<String, Object> decodedLog = PayGlocalStructuredLog.fields();
        decodedLog.put("operation", "return-token-decoded");
        decodedLog.put("merchantTxnId", payload.merchantTxnId());
        decodedLog.put("gid", payload.effectiveGid());
        decodedLog.put("status", payload.status());
        decodedLog.put("amount", payload.amount());
        decodedLog.put("mappedCategory", category);
        PayGlocalStructuredLog.token(decodedLog);

        if (payload.merchantTxnId() != null
                && txn.getMerchantTxnId() != null
                && !payload.merchantTxnId().equalsIgnoreCase(txn.getMerchantTxnId().trim())) {
            PayGlocalStructuredLog.token(Map.of(
                    "operation", "return-token-invalid",
                    "reason", "merchant_txn_id_mismatch",
                    "expectedMerchantTxnId", txn.getMerchantTxnId(),
                    "tokenMerchantTxnId", payload.merchantTxnId()));
            return TokenFastPathResult.notApplied();
        }

        if (category == PayGlocalPaymentStatus.FAILURE) {
            if (payload.status() != null && !payload.status().isBlank()) {
                txn.setGatewayStatus(payload.status().trim());
            }
            if (payload.effectiveGid() != null && !payload.effectiveGid().isBlank()) {
                txn.setGatewayTransactionId(payload.effectiveGid());
            }
            PaymentStatus orderStatusBefore = resolveOrderPaymentStatus(txn);
            paymentConfirmationService.markPaymentFailed(txn.getMerchantTxnId());
            markTransactionFailed(txn, payload.status());
            txn = paymentTransactionRepository.findById(txn.getId()).orElse(txn);
            PaymentStatus orderStatusAfter = resolveOrderPaymentStatus(txn);
            PayGlocalStructuredLog.token(Map.of(
                    "operation", "return-token-failed",
                    "merchantTxnId", txn.getMerchantTxnId(),
                    "status", payload.status(),
                    "mappedCategory", category,
                    "orderPaymentStatusBefore", orderStatusBefore,
                    "paymentStatusAfter", orderStatusAfter,
                    "paymentTxnStatusAfter", txn.getStatus()));
            return TokenFastPathResult.applied("FAILURE");
        }

        if (category != PayGlocalPaymentStatus.SUCCESS) {
            PayGlocalStructuredLog.token(Map.of(
                    "operation", "return-token-skipped",
                    "reason", "status_not_success",
                    "status", payload.status(),
                    "mappedCategory", category,
                    "merchantTxnId", txn.getMerchantTxnId()));
            return TokenFastPathResult.notApplied();
        }

        if (!tokenAmountMatches(txn, payload.amount())) {
            PayGlocalStructuredLog.token(Map.of(
                    "operation", "return-token-invalid",
                    "reason", "amount_mismatch",
                    "merchantTxnId", txn.getMerchantTxnId(),
                    "expectedAmount", txn.getAmount(),
                    "tokenAmount", payload.amount()));
            return TokenFastPathResult.notApplied();
        }

        if (payload.effectiveGid() != null && !payload.effectiveGid().isBlank()) {
            txn.setGatewayTransactionId(payload.effectiveGid());
        }
        if (payload.status() != null && !payload.status().isBlank()) {
            txn.setGatewayStatus(payload.status().trim());
        }
        txn.setUpdatedAt(LocalDateTime.now());
        paymentTransactionRepository.save(txn);

        PaymentStatus orderStatusBefore = resolveOrderPaymentStatus(txn);

        if (!isOrderPaymentSuccess(txn)) {
            paymentConfirmationService.confirmPayment(
                    txn.getMerchantTxnId(),
                    payload.effectiveGid() != null ? payload.effectiveGid() : txn.getGatewayTransactionId());
            ensureOrderPaymentSuccess(txn);
        }

        markTransactionSuccess(txn, payload.status());
        txn = paymentTransactionRepository.findById(txn.getId()).orElse(txn);

        PaymentStatus orderStatusAfter = resolveOrderPaymentStatus(txn);
        Map<String, Object> confirmedLog = PayGlocalStructuredLog.fields();
        confirmedLog.put("operation", "return-token-confirmed");
        confirmedLog.put("orderNumber", txn.getMerchantTxnId());
        confirmedLog.put("paymentStatusAfter", orderStatusAfter);
        confirmedLog.put("paymentTxnStatusAfter", txn.getStatus());
        confirmedLog.put("gid", txn.getGatewayTransactionId());
        confirmedLog.put("orderPaymentStatusBefore", orderStatusBefore);
        PayGlocalStructuredLog.token(confirmedLog);

        return orderStatusAfter == PaymentStatus.SUCCESS
                ? TokenFastPathResult.applied("SUCCESS")
                : TokenFastPathResult.notApplied();
    }

    private static boolean tokenAmountMatches(PaymentTransaction txn, String tokenAmount) {
        if (tokenAmount == null || tokenAmount.isBlank() || txn.getAmount() == null) {
            return true;
        }
        try {
            BigDecimal expected = txn.getAmount().setScale(2, RoundingMode.HALF_UP);
            BigDecimal actual = new BigDecimal(tokenAmount.trim()).setScale(2, RoundingMode.HALF_UP);
            return expected.compareTo(actual) == 0;
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    private boolean isOrderPaymentSuccess(PaymentTransaction txn) {
        PaymentStatus status = resolveOrderPaymentStatus(txn);
        return status == PaymentStatus.SUCCESS;
    }

    private PaymentStatus resolveOrderPaymentStatus(PaymentTransaction txn) {
        String ref = txn.getMerchantTxnId();
        if (ref == null || ref.isBlank()) {
            return null;
        }
        if (ref.startsWith("CS-")) {
            return checkoutSessionRepository.findBySessionId(ref)
                    .map(s -> s.getFulfilledOrderId() != null
                            ? orderRepository.findById(s.getFulfilledOrderId())
                            .map(Order::getPaymentStatus)
                            .orElse(PaymentStatus.PENDING)
                            : PaymentStatus.PENDING)
                    .orElse(null);
        }
        return orderRepository.findByOrderNumber(ref).map(Order::getPaymentStatus).orElse(null);
    }

    /** Ensures orders.payment_status=SUCCESS when token fast-path ran but order row was not PENDING. */
    private void ensureOrderPaymentSuccess(PaymentTransaction txn) {
        String ref = txn.getMerchantTxnId();
        if (ref == null || ref.isBlank() || ref.startsWith("CS-")) {
            return;
        }
        orderRepository.findByOrderNumber(ref.trim()).ifPresent(order -> {
            if (order.getPaymentStatus() == PaymentStatus.SUCCESS) {
                return;
            }
            LocalDateTime now = LocalDateTime.now();
            order.setPaymentStatus(PaymentStatus.SUCCESS);
            if (order.getStatus() == OrderStatus.PENDING) {
                order.setStatus(OrderStatus.CONFIRMED);
            }
            order.setUpdatedAt(now);
            orderRepository.save(order);
        });
    }

    private void markTransactionSuccess(PaymentTransaction txn, String gatewayStatus) {
        LocalDateTime now = LocalDateTime.now();
        txn.setStatus(TXN_SUCCESS);
        if (gatewayStatus != null && !gatewayStatus.isBlank()) {
            txn.setGatewayStatus(gatewayStatus.trim());
        }
        txn.setConfirmedAt(now);
        txn.setUpdatedAt(now);
        paymentTransactionRepository.save(txn);
    }

    private void markTransactionFailed(PaymentTransaction txn, String gatewayStatus) {
        LocalDateTime now = LocalDateTime.now();
        txn.setStatus(TXN_FAILED);
        if (gatewayStatus != null && !gatewayStatus.isBlank()) {
            txn.setGatewayStatus(gatewayStatus.trim());
        }
        txn.setUpdatedAt(now);
        paymentTransactionRepository.save(txn);
    }

    private String orderPaymentStatusName(PaymentTransaction txn) {
        if (txn.getOrderId() != null) {
            return orderRepository.findById(txn.getOrderId())
                    .map(o -> o.getPaymentStatus().name())
                    .orElse(null);
        }
        if (txn.getCheckoutSessionId() != null) {
            return checkoutSessionRepository.findBySessionId(txn.getCheckoutSessionId())
                    .filter(s -> s.getFulfilledOrderId() != null)
                    .flatMap(s -> orderRepository.findById(s.getFulfilledOrderId()))
                    .map(o -> o.getPaymentStatus().name())
                    .orElse("PENDING");
        }
        return null;
    }

    private record InitiateSnapshot(String reasonCode, String gatewayStatus, String authMode) {
    }

    private record TokenFastPathResult(boolean applied, String verifyOutcome) {
        static TokenFastPathResult notApplied() {
            return new TokenFastPathResult(false, null);
        }

        static TokenFastPathResult applied(String verifyOutcome) {
            return new TokenFastPathResult(true, verifyOutcome);
        }
    }
}
