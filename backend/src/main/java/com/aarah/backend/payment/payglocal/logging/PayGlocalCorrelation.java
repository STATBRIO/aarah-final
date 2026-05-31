package com.aarah.backend.payment.payglocal.logging;

import org.slf4j.MDC;

import java.util.UUID;

/**
 * Per payment-attempt correlation via SLF4J MDC for end-to-end traceability.
 */
public final class PayGlocalCorrelation {

    public static final String MDC_CORRELATION_ID = "payglocalCorrelationId";
    public static final String MDC_MERCHANT_TXN_ID = "payglocalMerchantTxnId";
    public static final String MDC_ORDER_ID = "payglocalOrderId";

    private PayGlocalCorrelation() {
    }

    public static String newCorrelationId() {
        return UUID.randomUUID().toString();
    }

    public static void bind(String correlationId, String merchantTxnId, Long orderId) {
        if (correlationId != null && !correlationId.isBlank()) {
            MDC.put(MDC_CORRELATION_ID, correlationId);
        }
        if (merchantTxnId != null && !merchantTxnId.isBlank()) {
            MDC.put(MDC_MERCHANT_TXN_ID, merchantTxnId);
        }
        if (orderId != null) {
            MDC.put(MDC_ORDER_ID, String.valueOf(orderId));
        }
    }

    public static void bindMerchantTxnId(String merchantTxnId) {
        if (merchantTxnId != null && !merchantTxnId.isBlank()) {
            MDC.put(MDC_MERCHANT_TXN_ID, merchantTxnId);
        }
    }

    public static void clear() {
        MDC.remove(MDC_CORRELATION_ID);
        MDC.remove(MDC_MERCHANT_TXN_ID);
        MDC.remove(MDC_ORDER_ID);
    }

    public static String correlationId() {
        return MDC.get(MDC_CORRELATION_ID);
    }

    public static String merchantTxnId() {
        return MDC.get(MDC_MERCHANT_TXN_ID);
    }

    public static String orderId() {
        return MDC.get(MDC_ORDER_ID);
    }
}
