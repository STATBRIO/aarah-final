package com.aarah.backend.admin.dto;

import com.aarah.backend.order.dto.OrderResponse;

import java.math.BigDecimal;
import java.util.List;

/**
 * Admin dashboard summary payload.
 */
public class AdminDashboardResponse {

    private BigDecimal totalRevenue;
    private long totalOrders;
    private long totalCustomers;
    private List<OrderResponse> recentOrders;
    private List<TopProductResponse> topProducts;
    private List<RevenuePointResponse> revenueChart;
    private java.util.Map<String, Double> customerSplit;

    public AdminDashboardResponse(BigDecimal totalRevenue,
                                  long totalOrders,
                                  long totalCustomers,
                                  List<OrderResponse> recentOrders,
                                  List<TopProductResponse> topProducts,
                                  List<RevenuePointResponse> revenueChart,
                                  java.util.Map<String, Double> customerSplit) {
        this.totalRevenue = totalRevenue;
        this.totalOrders = totalOrders;
        this.totalCustomers = totalCustomers;
        this.recentOrders = recentOrders;
        this.topProducts = topProducts;
        this.revenueChart = revenueChart;
        this.customerSplit = customerSplit;
    }

    public java.util.Map<String, Double> getCustomerSplit() {
        return customerSplit;
    }

    public BigDecimal getTotalRevenue() {
        return totalRevenue;
    }

    public long getTotalOrders() {
        return totalOrders;
    }

    public long getTotalCustomers() {
        return totalCustomers;
    }

    public List<OrderResponse> getRecentOrders() {
        return recentOrders;
    }

    public List<TopProductResponse> getTopProducts() {
        return topProducts;
    }

    public List<RevenuePointResponse> getRevenueChart() {
        return revenueChart;
    }
}
