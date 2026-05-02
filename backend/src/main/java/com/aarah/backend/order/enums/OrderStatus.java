package com.aarah.backend.order.enums;

/**
 * Lifecycle status of an order.
 *
 * <p>Flow: PENDING → CONFIRMED → SHIPPED → DELIVERED. Terminal states include
 * CANCELLED and RETURNED.</p>
 */
public enum OrderStatus {

    /** Order placed; stock reserved. */
    PENDING,

    /** Payment confirmed / order accepted for fulfillment. */
    CONFIRMED,

    /** Internal processing has started. */
    PROCESSING,

    /** Order moved to fulfillment operations. */
    FULFILLMENT,

    /** Items are packed and ready for handover. */
    PACKED,

    /** Order handed to carrier. */
    SHIPPED,

    /** Courier has marked the shipment out for delivery. */
    OUT_FOR_DELIVERY,

    /** Delivered to customer. */
    DELIVERED,

    /** Cancelled before completion. */
    CANCELLED,

    /** Return completed after delivery. */
    RETURNED
}
