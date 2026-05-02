package com.aarah.backend.order.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request body for updating shipment tracking details.
 */
public class OrderTrackingPatchRequest {

    @NotBlank
    private String courierName;

    @NotBlank
    private String trackingId;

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
