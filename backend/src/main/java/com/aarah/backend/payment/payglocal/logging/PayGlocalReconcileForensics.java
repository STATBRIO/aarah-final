package com.aarah.backend.payment.payglocal.logging;

import com.aarah.backend.order.enums.PaymentStatus;
import com.aarah.backend.payment.entity.PaymentTransaction;
import com.aarah.backend.payment.payglocal.PayGlocalPaymentStatus;
import com.aarah.backend.payment.payglocal.dto.PayGlocalStatusResponse;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Temporary reconciliation forensics (status mapping + DB transitions).
 */
public final class PayGlocalReconcileForensics {

    private PayGlocalReconcileForensics() {
    }

    public static void logStatusApiParsed(
            String merchantTxnId,
            String rawStatusBody,
            PayGlocalStatusResponse response) {
        String gatewayStatus = response != null ? response.effectiveGatewayStatus() : null;
        String reasonCode = response != null ? response.effectiveReasonCode() : null;
        String normalized = PayGlocalPaymentStatus.normalize(gatewayStatus);
        PayGlocalPaymentStatus category = PayGlocalPaymentStatus.classify(gatewayStatus, reasonCode);

        Map<String, Object> info = PayGlocalStructuredLog.fields();
        info.put("operation", "reconcile-status-api-parsed");
        info.put("merchantTxnId", merchantTxnId);
        info.put("gatewayStatusRaw", gatewayStatus);
        info.put("gatewayStatusNormalized", normalized);
        info.put("reasonCode", reasonCode);
        info.put("mappedCategory", category);
        info.put("gid", response != null ? response.effectiveGid() : null);
        PayGlocalStructuredLog.callback(info);

        Map<String, Object> debug = PayGlocalStructuredLog.fields();
        debug.put("rawStatusApiBody", PayGlocalLogMasker.truncate(PayGlocalLogMasker.maskPayload(rawStatusBody), 8192));
        PayGlocalStructuredLog.callbackDebug(debug);
    }

    public static void logDbTransition(
            String merchantTxnId,
            PaymentTransaction txn,
            PaymentStatus orderPaymentStatusBefore,
            PaymentStatus orderPaymentStatusAfter,
            String verifyOutcome,
            PayGlocalPaymentStatus category,
            String skipReason) {
        Map<String, Object> fields = PayGlocalStructuredLog.fields();
        fields.put("operation", "reconcile-db-transition");
        fields.put("merchantTxnId", merchantTxnId);
        fields.put("paymentTxnStatusBefore", txn != null ? txn.getStatus() : null);
        fields.put("paymentTxnGatewayStatus", txn != null ? txn.getGatewayStatus() : null);
        fields.put("orderPaymentStatusBefore", orderPaymentStatusBefore);
        fields.put("orderPaymentStatusAfter", orderPaymentStatusAfter);
        fields.put("verifyOutcome", verifyOutcome);
        fields.put("mappedCategory", category);
        if (skipReason != null) {
            fields.put("successTransitionSkippedReason", skipReason);
        }
        PayGlocalStructuredLog.callback(fields);
    }

    public static void logFrontendReconcileResponse(
            String reference,
            String paymentStatusReturned,
            boolean terminalApplied) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("operation", "frontend-reconcile-response");
        fields.put("reference", reference);
        fields.put("paymentStatusReturned", paymentStatusReturned);
        fields.put("terminalApplied", terminalApplied);
        PayGlocalStructuredLog.response(fields);
    }
}
