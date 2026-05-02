package com.aarah.backend.order.enums;

/**
 * Enum representing the payment status of an order.
 *
 * <p>
 * This enum tracks the state of payment independently
 * from the order status.
 * </p>
 *
 * <p>
 * Separation of payment status and order status allows:
 * - better tracking of payment failures
 * - support for retries
 * - integration with multiple payment gateways
 * </p>
 *
 * Example Flow:
 *
 * PENDING → SUCCESS
 * PENDING → FAILED
 *
 * <p>
 * Stored in database as STRING for readability.
 * </p>
 */
public enum PaymentStatus {

    /**
     * Payment has not been completed yet.
     */
    PENDING,

    /**
     * Payment completed successfully.
     */
    SUCCESS,

    /**
     * Payment failed due to gateway or user issue.
     */
    FAILED
}