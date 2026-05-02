package com.aarah.backend.order.mapper;

import com.aarah.backend.order.enums.OrderStatus;

/**
 * Centralized status mapping between backend enum and admin UI labels.
 */
public final class AdminOrderStatusMapper {

    private AdminOrderStatusMapper() {
    }

    public static String toUi(OrderStatus status) {
        if (status == null) {
            return "Pending";
        }
        return switch (status) {
            case PENDING -> "Pending";
            case CONFIRMED -> "Confirmed";
            case PROCESSING -> "Processing";
            case FULFILLMENT -> "Fulfillment";
            case PACKED -> "Packed";
            case SHIPPED -> "Shipped";
            case OUT_FOR_DELIVERY -> "Out for Delivery";
            case DELIVERED -> "Delivered";
            case CANCELLED -> "Cancelled";
            case RETURNED -> "Returned";
        };
    }
}
