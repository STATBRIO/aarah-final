package com.aarah.backend.order.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request body for admin order status update.
 */
public class OrderStatusPatchRequest {

    @NotBlank
    private String status;
    private String courierName;
    private String trackingId;

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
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
}
