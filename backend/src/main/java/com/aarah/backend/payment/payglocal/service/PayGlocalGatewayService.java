package com.aarah.backend.payment.payglocal.service;

import com.aarah.backend.checkout.repository.CheckoutSessionRepository;
import com.aarah.backend.order.enums.PaymentStatus;
import com.aarah.backend.order.repository.OrderRepository;
import com.aarah.backend.payment.entity.PaymentTransaction;
import com.aarah.backend.payment.entity.PaymentWebhookEvent;
import com.aarah.backend.payment.payglocal.PayGlocalCallbackParser;
import com.aarah.backend.payment.payglocal.PayGlocalCallbackParser.ParsedCallback;
import com.aarah.backend.payment.payglocal.PayGlocalPaymentStatus;
import com.aarah.backend.payment.payglocal.client.PayGlocalApiException;
import com.aarah.backend.payment.payglocal.client.PayGlocalStatusClient;
import com.aarah.backend.payment.payglocal.dto.PayGlocalCallbackHandleResult;
import com.aarah.backend.payment.payglocal.dto.PayGlocalStatusResponse;
import com.aarah.backend.payment.repository.PaymentTransactionRepository;
import com.aarah.backend.payment.repository.PaymentWebhookEventRepository;
import com.aarah.backend.payment.service.PaymentConfirmationService;
import com.aarah.backend.payment.payglocal.logging.PayGlocalCorrelation;
import com.aarah.backend.payment.payglocal.logging.PayGlocalLogMasker;
import com.aarah.backend.payment.payglocal.logging.PayGlocalReconcileForensics;
import com.aarah.backend.payment.payglocal.logging.PayGlocalStructuredLog;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * PayGlocal Phase 2: callback ingestion, Status API verification, reconciliation.
 */
@Service
public class PayGlocalGatewayService {

    private static final String GATEWAY_PAYGLOCAL = "PAYGLOCAL";
    private static final String TXN_SUCCESS = "SUCCESS";
    private static final String TXN_FAILED = "FAILED";
    private static final String TXN_PENDING = "PENDING";

    private final PayGlocalStatusClient statusClient;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final PaymentWebhookEventRepository webhookEventRepository;
    private final PaymentConfirmationService paymentConfirmationService;
    private final OrderRepository orderRepository;
    private final CheckoutSessionRepository checkoutSessionRepository;
    private final ObjectMapper objectMapper;

    public PayGlocalGatewayService(PayGlocalStatusClient statusClient,
                                   PaymentTransactionRepository paymentTransactionRepository,
                                   PaymentWebhookEventRepository webhookEventRepository,
                                   PaymentConfirmationService paymentConfirmationService,
                                   OrderRepository orderRepository,
                                   CheckoutSessionRepository checkoutSessionRepository,
                                   ObjectMapper objectMapper) {
        this.statusClient = statusClient;
        this.paymentTransactionRepository = paymentTransactionRepository;
        this.webhookEventRepository = webhookEventRepository;
        this.paymentConfirmationService = paymentConfirmationService;
        this.orderRepository = orderRepository;
        this.checkoutSessionRepository = checkoutSessionRepository;
        this.objectMapper = objectMapper;
    }

    /**
     * Server callback from PayGlocal — never confirms without Status API verification.
     */
    @Transactional
    public PayGlocalCallbackHandleResult handleCallback(String rawPayload) {
        ParsedCallback parsed = PayGlocalCallbackParser.parse(rawPayload, objectMapper);
        PayGlocalCorrelation.bindMerchantTxnId(parsed.merchantTxnId);

        Map<String, Object> received = PayGlocalStructuredLog.fields();
        received.put("operation", "gateway-callback-received");
        received.put("gid", parsed.gid);
        received.put("gatewayStatus", parsed.status);
        received.put("merchantTxnId", parsed.merchantTxnId);
        received.put("merchantUniqueId", parsed.merchantUniqueId);
        PayGlocalStructuredLog.callback(received);

        Map<String, Object> payloadDebug = PayGlocalStructuredLog.fields();
        payloadDebug.put("callbackPayload", PayGlocalLogMasker.maskPayload(rawPayload));
        PayGlocalStructuredLog.callbackDebug(payloadDebug);

        boolean duplicate = !registerCallbackEvent(parsed, rawPayload);
        if (duplicate) {
            PayGlocalStructuredLog.callback(Map.of(
                    "operation", "gateway-callback-duplicate",
                    "merchantTxnId", parsed.merchantTxnId));
            if (parsed.merchantTxnId != null && !parsed.merchantTxnId.isBlank()) {
                boolean healed = reconcileByMerchantReference(parsed.merchantTxnId.trim());
                return new PayGlocalCallbackHandleResult(
                        parsed, true, true, true, healed, healed ? "DUPLICATE_RECONCILED" : "DUPLICATE_NO_CHANGE");
            }
            return new PayGlocalCallbackHandleResult(parsed, true, false, false, false, "DUPLICATE_IGNORED");
        }

        Optional<PaymentTransaction> txnOpt = resolveTransaction(parsed);
        if (txnOpt.isEmpty()) {
            PayGlocalStructuredLog.error(
                    "PayGlocal callback: no payment transaction",
                    Map.of(
                            "gid", parsed.gid,
                            "merchantTxnId", parsed.merchantTxnId,
                            "merchantUniqueId", parsed.merchantUniqueId));
            if (parsed.merchantTxnId != null && !parsed.merchantTxnId.isBlank()) {
                boolean healed = reconcileByMerchantReference(parsed.merchantTxnId.trim());
                return new PayGlocalCallbackHandleResult(
                        parsed, false, false, true, healed, healed ? "RECONCILED_BY_REFERENCE" : "TXN_NOT_FOUND");
            }
            return new PayGlocalCallbackHandleResult(parsed, false, false, false, false, "TXN_NOT_FOUND");
        }

        PaymentTransaction txn = txnOpt.get();
        mergeCallbackHints(txn, parsed);
        txn.setRawCallbackPayload(truncate(rawPayload, 16_000));
        txn.setUpdatedAt(LocalDateTime.now());
        paymentTransactionRepository.save(txn);

        String outcome = verifyAndApply(txn, false);
        boolean terminal = "SUCCESS".equals(outcome) || "FAILURE".equals(outcome);
        return new PayGlocalCallbackHandleResult(parsed, false, true, true, terminal, outcome);
    }

    /** Optional signed webhook — same Status API verification path as callback. */
    @Transactional
    public void handleWebhookPayload(String rawPayload) {
        ParsedCallback parsed = PayGlocalCallbackParser.parse(rawPayload, objectMapper);
        if (!registerWebhookEvent(parsed, rawPayload)) {
            return;
        }
        resolveTransaction(parsed).ifPresent(txn -> {
            txn.setRawCallbackPayload(truncate(rawPayload, 16_000));
            verifyAndApply(txn, false);
        });
        if (parsed.merchantTxnId != null && !parsed.merchantTxnId.isBlank()) {
            reconcileByMerchantReference(parsed.merchantTxnId.trim());
        }
    }

    @Transactional
    public boolean reconcileTransaction(PaymentTransaction txn) {
        txn.setReconciliationAttempts(txn.getReconciliationAttempts() + 1);
        txn.setUpdatedAt(LocalDateTime.now());
        paymentTransactionRepository.save(txn);
        String outcome = verifyAndApply(txn, true);
        return "SUCCESS".equals(outcome) || "FAILURE".equals(outcome);
    }

    @Transactional
    public int reconcileStalePayments(LocalDateTime cutoff, int maxAttempts) {
        List<PaymentTransaction> stale =
                paymentTransactionRepository.findStaleForReconciliation(cutoff, maxAttempts);
        int healed = 0;
        for (PaymentTransaction txn : stale) {
            try {
                if (reconcileTransaction(txn)) {
                    healed++;
                }
            } catch (Exception ex) {
                PayGlocalStructuredLog.error(
                        "PayGlocal reconciliation failed",
                        ex,
                        Map.of("txnId", txn.getId(), "merchantTxnId", txn.getMerchantTxnId()));
            }
        }
        if (!stale.isEmpty()) {
            PayGlocalStructuredLog.callback(Map.of(
                    "operation", "reconciliation-batch",
                    "batchSize", stale.size(),
                    "healed", healed));
        }
        return healed;
    }

    @Transactional
    public boolean reconcileByMerchantReference(String merchantTxnId) {
        PayGlocalStructuredLog.callback(Map.of(
                "operation", "reconcile-by-reference",
                "merchantTxnId", merchantTxnId));
        return paymentTransactionRepository
                .findTopByMerchantTxnIdOrderByCreatedAtDesc(merchantTxnId.trim())
                .map(txn -> {
                    txn.setReconciliationAttempts(txn.getReconciliationAttempts() + 1);
                    txn.setUpdatedAt(LocalDateTime.now());
                    paymentTransactionRepository.save(txn);
                    String outcome = verifyAndApply(txn, true);
                    return "SUCCESS".equals(outcome) || "FAILURE".equals(outcome);
                })
                .orElseGet(() -> {
                    PayGlocalStructuredLog.error(
                            "PayGlocal reconcile: no transaction",
                            Map.of("merchantTxnId", merchantTxnId));
                    return false;
                });
    }

    /**
     * @return outcome token: SUCCESS, FAILURE, PENDING, ALREADY_CONFIRMED, NO_STATUS_ID, ERROR, AMOUNT_MISMATCH
     */
    public String verifyAndApply(PaymentTransaction txn, boolean fromReconciliation) {
        String merchantTxnId = txn.getMerchantTxnId();
        PaymentStatus orderStatusBefore = resolveOrderPaymentStatus(txn);

        if (txn.getConfirmedAt() != null || TXN_SUCCESS.equals(txn.getStatus())) {
            PayGlocalReconcileForensics.logDbTransition(
                    merchantTxnId, txn, orderStatusBefore, orderStatusBefore, "ALREADY_CONFIRMED",
                    PayGlocalPaymentStatus.SUCCESS, "payment_transaction_already_confirmed");
            return "ALREADY_CONFIRMED";
        }

        String statusId = resolveStatusApiId(txn);
        if (statusId == null || statusId.isBlank()) {
            PayGlocalStructuredLog.error(
                    "PayGlocal status verify skipped: no gid/muid",
                    Map.of("txnId", txn.getId(), "merchantTxnId", merchantTxnId));
            PayGlocalReconcileForensics.logDbTransition(
                    merchantTxnId, txn, orderStatusBefore, orderStatusBefore, "NO_STATUS_ID",
                    PayGlocalPaymentStatus.UNKNOWN, "missing_gid_and_merchant_unique_id");
            return "NO_STATUS_ID";
        }

        PayGlocalStatusResponse statusResponse;
        String rawStatus;
        try {
            statusResponse = statusClient.fetchStatus(statusId);
            rawStatus = objectMapper.writeValueAsString(statusResponse);
        } catch (PayGlocalApiException ex) {
            PayGlocalStructuredLog.error(
                    "PayGlocal status verify failed",
                    ex,
                    Map.of("statusId", statusId, "merchantTxnId", merchantTxnId));
            touchStatusCheck(txn);
            paymentTransactionRepository.save(txn);
            String outcome = ex.getMessage() != null && ex.getMessage().contains("AUTH_MISSING")
                    ? "API_KEY_MISSING"
                    : "ERROR";
            PayGlocalReconcileForensics.logDbTransition(
                    merchantTxnId, txn, orderStatusBefore, resolveOrderPaymentStatus(txn), outcome,
                    PayGlocalPaymentStatus.UNKNOWN, "status_api_call_failed");
            return outcome;
        } catch (Exception ex) {
            PayGlocalStructuredLog.error(
                    "PayGlocal status serialize failed",
                    ex,
                    Map.of("merchantTxnId", merchantTxnId));
            touchStatusCheck(txn);
            paymentTransactionRepository.save(txn);
            PayGlocalReconcileForensics.logDbTransition(
                    merchantTxnId, txn, orderStatusBefore, resolveOrderPaymentStatus(txn), "ERROR",
                    PayGlocalPaymentStatus.UNKNOWN, "status_response_serialize_failed");
            return "ERROR";
        }

        PayGlocalReconcileForensics.logStatusApiParsed(merchantTxnId, rawStatus, statusResponse);
        applyStatusResponse(txn, statusResponse, truncate(rawStatus, 16_000));

        String gatewayStatus = statusResponse.effectiveGatewayStatus();
        String reasonCode = statusResponse.effectiveReasonCode();
        PayGlocalPaymentStatus category = PayGlocalPaymentStatus.classify(gatewayStatus, reasonCode);
        PayGlocalStructuredLog.callback(Map.of(
                "operation", "status-verify-result",
                "gid", statusResponse.effectiveGid(),
                "gatewayStatus", gatewayStatus,
                "gatewayStatusNormalized", PayGlocalPaymentStatus.normalize(gatewayStatus),
                "reasonCode", reasonCode,
                "category", category,
                "merchantTxnId", merchantTxnId,
                "fromReconciliation", fromReconciliation,
                "signatureVerificationResult", "status_api_verified"));

        if (category == PayGlocalPaymentStatus.SUCCESS) {
            if (!amountAndCurrencyMatch(txn, statusResponse)) {
                PayGlocalStructuredLog.error(
                        "PayGlocal amount/currency mismatch",
                        Map.of(
                                "merchantTxnId", merchantTxnId,
                                "expectedAmount", txn.getAmount(),
                                "expectedCurrency", txn.getCurrency()));
                PayGlocalReconcileForensics.logDbTransition(
                        merchantTxnId, txn, orderStatusBefore, resolveOrderPaymentStatus(txn), "AMOUNT_MISMATCH",
                        category, "amount_or_currency_mismatch");
                return "AMOUNT_MISMATCH";
            }
            if (isOrderAlreadyPaid(txn)) {
                markTransactionSuccess(txn, gatewayStatus);
                PayGlocalReconcileForensics.logDbTransition(
                        merchantTxnId, txn, orderStatusBefore, resolveOrderPaymentStatus(txn), "SUCCESS",
                        category, "order_already_paid_txn_marked_success");
                return "SUCCESS";
            }
            paymentConfirmationService.confirmPayment(
                    merchantTxnId,
                    statusResponse.effectiveGid() != null ? statusResponse.effectiveGid() : txn.getGatewayTransactionId());
            markTransactionSuccess(txn, gatewayStatus);
            PayGlocalReconcileForensics.logDbTransition(
                    merchantTxnId, txn, orderStatusBefore, resolveOrderPaymentStatus(txn), "SUCCESS", category, null);
            return "SUCCESS";
        }

        if (category == PayGlocalPaymentStatus.FAILURE) {
            paymentConfirmationService.markPaymentFailed(merchantTxnId);
            txn.setStatus(TXN_FAILED);
            txn.setGatewayStatus(gatewayStatus);
            txn.setUpdatedAt(LocalDateTime.now());
            paymentTransactionRepository.save(txn);
            PayGlocalReconcileForensics.logDbTransition(
                    merchantTxnId, txn, orderStatusBefore, resolveOrderPaymentStatus(txn), "FAILURE", category, null);
            return "FAILURE";
        }

        if (category == PayGlocalPaymentStatus.PENDING) {
            txn.setStatus(TXN_PENDING);
            txn.setUpdatedAt(LocalDateTime.now());
            paymentTransactionRepository.save(txn);
            PayGlocalReconcileForensics.logDbTransition(
                    merchantTxnId, txn, orderStatusBefore, resolveOrderPaymentStatus(txn), "PENDING", category,
                    "gateway_status_still_pending");
            return "PENDING";
        }

        PayGlocalReconcileForensics.logDbTransition(
                merchantTxnId,
                txn,
                orderStatusBefore,
                resolveOrderPaymentStatus(txn),
                "UNKNOWN",
                category,
                "unmapped_gateway_status="
                        + PayGlocalPaymentStatus.normalize(gatewayStatus)
                        + " reasonCode="
                        + reasonCode);
        return "UNKNOWN";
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
                            .map(o -> o.getPaymentStatus())
                            .orElse(PaymentStatus.PENDING)
                            : PaymentStatus.PENDING)
                    .orElse(null);
        }
        return orderRepository.findByOrderNumber(ref).map(o -> o.getPaymentStatus()).orElse(null);
    }

    private void markTransactionSuccess(PaymentTransaction txn, String gatewayStatus) {
        LocalDateTime now = LocalDateTime.now();
        txn.setStatus(TXN_SUCCESS);
        txn.setGatewayStatus(gatewayStatus);
        txn.setConfirmedAt(now);
        txn.setUpdatedAt(now);
        paymentTransactionRepository.save(txn);
    }

    private boolean isOrderAlreadyPaid(PaymentTransaction txn) {
        String ref = txn.getMerchantTxnId();
        if (ref == null) {
            return false;
        }
        if (ref.startsWith("CS-")) {
            return checkoutSessionRepository.findBySessionId(ref)
                    .map(s -> s.getFulfilledOrderId() != null)
                    .orElse(false);
        }
        return orderRepository.findByOrderNumber(ref)
                .map(o -> o.getPaymentStatus() == PaymentStatus.SUCCESS)
                .orElse(false);
    }

    private void applyStatusResponse(PaymentTransaction txn, PayGlocalStatusResponse response, String rawJson) {
        LocalDateTime now = LocalDateTime.now();
        String gid = response.effectiveGid();
        if (gid != null && !gid.isBlank()) {
            txn.setGatewayTransactionId(gid);
        }
        txn.setGatewayStatus(response.effectiveGatewayStatus());
        if (response.getData() != null) {
            if (response.getData().getReasonCode() != null) {
                txn.setReasonCode(response.getData().getReasonCode());
            }
            if (response.getData().getDetailedMessage() != null) {
                txn.setDetailedMessage(response.getData().getDetailedMessage());
            }
        } else if (response.getReasonCode() != null) {
            txn.setReasonCode(response.getReasonCode());
        }
        txn.setRawStatusResponse(rawJson);
        txn.setLastStatusCheckAt(now);
        txn.setUpdatedAt(now);
        paymentTransactionRepository.save(txn);
    }

    private void touchStatusCheck(PaymentTransaction txn) {
        txn.setLastStatusCheckAt(LocalDateTime.now());
    }

    private void mergeCallbackHints(PaymentTransaction txn, ParsedCallback parsed) {
        if (parsed.gid != null && !parsed.gid.isBlank()) {
            txn.setGatewayTransactionId(parsed.gid);
        }
        if (parsed.status != null && !parsed.status.isBlank()) {
            txn.setGatewayStatus(parsed.status.trim().toUpperCase());
        }
    }

    private Optional<PaymentTransaction> resolveTransaction(ParsedCallback parsed) {
        if (parsed.gid != null && !parsed.gid.isBlank()) {
            Optional<PaymentTransaction> byGid = paymentTransactionRepository.findByGatewayTransactionId(parsed.gid);
            if (byGid.isPresent()) {
                return byGid;
            }
        }
        if (parsed.merchantUniqueId != null && !parsed.merchantUniqueId.isBlank()) {
            Optional<PaymentTransaction> byMuid =
                    paymentTransactionRepository.findByMerchantUniqueId(parsed.merchantUniqueId);
            if (byMuid.isPresent()) {
                return byMuid;
            }
        }
        if (parsed.merchantTxnId != null && !parsed.merchantTxnId.isBlank()) {
            return paymentTransactionRepository.findTopByMerchantTxnIdOrderByCreatedAtDesc(parsed.merchantTxnId.trim());
        }
        return Optional.empty();
    }

    private static String resolveStatusApiId(PaymentTransaction txn) {
        if (txn.getGatewayTransactionId() != null && !txn.getGatewayTransactionId().isBlank()) {
            return txn.getGatewayTransactionId();
        }
        return txn.getMerchantUniqueId();
    }

    private boolean amountAndCurrencyMatch(PaymentTransaction txn, PayGlocalStatusResponse response) {
        if (response.getData() == null) {
            return true;
        }
        String responseAmount = response.getData().getAmount();
        String responseCurrency = response.getData().getCurrency();
        if (responseAmount == null || responseAmount.isBlank()) {
            return true;
        }
        try {
            BigDecimal expected = txn.getAmount().setScale(2, RoundingMode.HALF_UP);
            BigDecimal actual = new BigDecimal(responseAmount.trim()).setScale(2, RoundingMode.HALF_UP);
            if (expected.compareTo(actual) != 0) {
                return false;
            }
        } catch (NumberFormatException ex) {
            PayGlocalStructuredLog.error(
                    "PayGlocal status amount parse failed",
                    ex,
                    Map.of("responseAmount", responseAmount));
            return false;
        }
        if (responseCurrency != null
                && !responseCurrency.isBlank()
                && txn.getCurrency() != null
                && !responseCurrency.equalsIgnoreCase(txn.getCurrency())) {
            return false;
        }
        return true;
    }

    private boolean registerCallbackEvent(ParsedCallback parsed, String rawPayload) {
        String eventId = parsed.idempotencyKey();
        return registerEvent(eventId, parsed, rawPayload, "CALLBACK");
    }

    private boolean registerWebhookEvent(ParsedCallback parsed, String rawPayload) {
        String eventId = parsed.merchantTxnId != null
                ? "wh-" + parsed.merchantTxnId + "-" + (parsed.status != null ? parsed.status : "unknown")
                : "wh-" + Integer.toHexString(rawPayload.hashCode());
        return registerEvent(eventId, parsed, rawPayload, "WEBHOOK");
    }

    private boolean registerEvent(String eventId, ParsedCallback parsed, String rawPayload, String source) {
        if (webhookEventRepository.findByGatewayAndEventId(GATEWAY_PAYGLOCAL, eventId).isPresent()) {
            PayGlocalStructuredLog.callback(Map.of(
                    "operation", "duplicate-event-ignored",
                    "source", source,
                    "eventId", eventId));
            return false;
        }
        PaymentWebhookEvent event = new PaymentWebhookEvent();
        event.setGateway(GATEWAY_PAYGLOCAL);
        event.setEventId(eventId);
        event.setMerchantTxnId(parsed.merchantTxnId);
        event.setPaymentStatus(parsed.status);
        event.setProcessed(false);
        event.setRawPayload(truncate(rawPayload, 16_000));
        event.setCreatedAt(LocalDateTime.now());
        try {
            webhookEventRepository.save(event);
            return true;
        } catch (DataIntegrityViolationException ex) {
            PayGlocalStructuredLog.callback(Map.of(
                    "operation", "race-duplicate-event",
                    "source", source,
                    "eventId", eventId));
            return false;
        }
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return null;
        }
        return s.length() <= max ? s : s.substring(0, max);
    }
}
