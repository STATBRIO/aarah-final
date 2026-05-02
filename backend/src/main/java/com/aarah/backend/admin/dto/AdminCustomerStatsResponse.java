package com.aarah.backend.admin.dto;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Dashboard metrics for Customer Manager (matches frontend {@code stats} object).
 */
public class AdminCustomerStatsResponse {

    private long total;
    private long active;
    private long blocked;
    private long pending;
    private long newThisMonth;
    private BigDecimal totalRevenue;
    private BigDecimal avgLTV;
    private Map<String, Long> tierBreakdown = new LinkedHashMap<>();
    private List<AdminCustomerTopSpender> topSpenders = List.of();

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public long getActive() {
        return active;
    }

    public void setActive(long active) {
        this.active = active;
    }

    public long getBlocked() {
        return blocked;
    }

    public void setBlocked(long blocked) {
        this.blocked = blocked;
    }

    public long getPending() {
        return pending;
    }

    public void setPending(long pending) {
        this.pending = pending;
    }

    public long getNewThisMonth() {
        return newThisMonth;
    }

    public void setNewThisMonth(long newThisMonth) {
        this.newThisMonth = newThisMonth;
    }

    public BigDecimal getTotalRevenue() {
        return totalRevenue;
    }

    public void setTotalRevenue(BigDecimal totalRevenue) {
        this.totalRevenue = totalRevenue;
    }

    public BigDecimal getAvgLTV() {
        return avgLTV;
    }

    public void setAvgLTV(BigDecimal avgLTV) {
        this.avgLTV = avgLTV;
    }

    public Map<String, Long> getTierBreakdown() {
        return tierBreakdown;
    }

    public void setTierBreakdown(Map<String, Long> tierBreakdown) {
        this.tierBreakdown = tierBreakdown;
    }

    public List<AdminCustomerTopSpender> getTopSpenders() {
        return topSpenders;
    }

    public void setTopSpenders(List<AdminCustomerTopSpender> topSpenders) {
        this.topSpenders = topSpenders;
    }
}
