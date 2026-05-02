package com.aarah.backend.admin.dto;

import java.math.BigDecimal;

/**
 * Time-series revenue point for charting.
 */
public class RevenuePointResponse {

    private String label;
    private BigDecimal revenue;

    public RevenuePointResponse(String label, BigDecimal revenue) {
        this.label = label;
        this.revenue = revenue;
    }

    public String getLabel() {
        return label;
    }

    public BigDecimal getRevenue() {
        return revenue;
    }
}
