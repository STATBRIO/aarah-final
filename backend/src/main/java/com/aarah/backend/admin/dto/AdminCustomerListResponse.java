package com.aarah.backend.admin.dto;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Customer Manager list payload (matches frontend contract exactly).
 */
public class AdminCustomerListResponse {

    private List<AdminCustomerResponse> customers = List.of();
    private long total;
    private Map<String, Long> statusCounts = new LinkedHashMap<>();
    private Map<String, Long> tierCounts = new LinkedHashMap<>();
    private AdminCustomerStatsResponse stats;

    public List<AdminCustomerResponse> getCustomers() {
        return customers;
    }

    public void setCustomers(List<AdminCustomerResponse> customers) {
        this.customers = customers;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public Map<String, Long> getStatusCounts() {
        return statusCounts;
    }

    public void setStatusCounts(Map<String, Long> statusCounts) {
        this.statusCounts = statusCounts;
    }

    public Map<String, Long> getTierCounts() {
        return tierCounts;
    }

    public void setTierCounts(Map<String, Long> tierCounts) {
        this.tierCounts = tierCounts;
    }

    public AdminCustomerStatsResponse getStats() {
        return stats;
    }

    public void setStats(AdminCustomerStatsResponse stats) {
        this.stats = stats;
    }
}
