package com.aarah.backend.order.dto;

import com.aarah.backend.order.enums.OrderStatus;

import java.time.LocalDateTime;

/**
 * One point on an order status timeline (synthetic timestamps when history is not persisted).
 */
public class TimelineItem {

    private OrderStatus status;
    private LocalDateTime timestamp;

    public TimelineItem() {
    }

    public TimelineItem(OrderStatus status, LocalDateTime timestamp) {
        this.status = status;
        this.timestamp = timestamp;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }
}
