package com.aarah.backend.admin.controller;

import com.aarah.backend.admin.dto.AdminDashboardResponse;
import com.aarah.backend.admin.service.AdminDashboardService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * Admin dashboard metrics and export endpoints.
 */
@RestController
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
@RequestMapping("/api/admin/dashboard")
public class AdminDashboardController {

    private final AdminDashboardService adminDashboardService;

    public AdminDashboardController(AdminDashboardService adminDashboardService) {
        this.adminDashboardService = adminDashboardService;
    }

    /**
     * Returns dashboard metrics for the selected range.
     *
     * @param range today|7d|30d|90d|12m
     * @return dashboard response
     */
    @GetMapping
    public AdminDashboardResponse get(@RequestParam(defaultValue = "30d") String range) {
        return adminDashboardService.getDashboard(range);
    }

    /**
     * Exports dashboard metrics as CSV.
     *
     * @param range today|7d|30d|90d|12m
     * @return csv attachment
     */
    @PostMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam(defaultValue = "30d") String range) {
        byte[] csv = adminDashboardService.exportCsv(range);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=dashboard.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }
}
