package com.aarah.backend.admin.service;

import com.aarah.backend.admin.dto.AdminDashboardResponse;

/**
 * Admin dashboard metrics service.
 */
public interface AdminDashboardService {

    /**
     * Computes dashboard metrics for a time range.
     *
     * @param range one of today, 7d, 30d, 90d, 12m
     * @return dashboard payload
     */
    AdminDashboardResponse getDashboard(String range);

    /**
     * Exports dashboard metrics as CSV bytes.
     *
     * @param range range filter
     * @return csv bytes
     */
    byte[] exportCsv(String range);
}
