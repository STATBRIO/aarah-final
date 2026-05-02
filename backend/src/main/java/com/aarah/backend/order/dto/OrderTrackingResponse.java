package com.aarah.backend.order.dto;

import com.aarah.backend.order.enums.OrderStatus;

import java.util.ArrayList;
import java.util.List;

/**
 * Tracking details for an order: courier fields (legacy), current status, and a synthetic timeline.
 */
public class OrderTrackingResponse {

    private Long orderId;
    private String courierName;
    private String trackingId;
    private OrderStatus status;
    private List<TimelineItem> timeline = new ArrayList<>();

    public OrderTrackingResponse() {
    }

    public OrderTrackingResponse(Long orderId, String courierName, String trackingId,
                                 OrderStatus status, List<TimelineItem> timeline) {
        this.orderId = orderId;
        this.courierName = courierName;
        this.trackingId = trackingId;
        this.status = status;
        this.timeline = timeline != null ? new ArrayList<>(timeline) : new ArrayList<>();
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public String getCourierName() {
        return courierName;
    }

    public void setCourierName(String courierName) {
        this.courierName = courierName;
    }

    public String getTrackingId() {
        return trackingId;
    }

    public void setTrackingId(String trackingId) {
        this.trackingId = trackingId;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public List<TimelineItem> getTimeline() {
        return timeline;
    }

    public void setTimeline(List<TimelineItem> timeline) {
        this.timeline = timeline != null ? new ArrayList<>(timeline) : new ArrayList<>();
    }
}
