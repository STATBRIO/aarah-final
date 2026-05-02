package com.aarah.backend.order.dto.admin;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Admin orders list API contract for the admin UI.
 */
public class AdminOrdersResponse {

    private List<AdminOrderDTO> orders = new ArrayList<>();
    private long total;
    private Map<String, Long> statusCounts = new LinkedHashMap<>();

    public List<AdminOrderDTO> getOrders() {
        return orders;
    }

    public void setOrders(List<AdminOrderDTO> orders) {
        this.orders = orders;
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
}
