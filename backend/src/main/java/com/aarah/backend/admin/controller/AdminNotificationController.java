package com.aarah.backend.admin.controller;

import com.aarah.backend.admin.dto.AdminNotificationsResponse;
import com.aarah.backend.admin.service.AdminNotificationService;
import com.aarah.backend.common.api.SkipApiResponseWrapper;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Admin notifications endpoints used by sidebar bell UI.
 */
@RestController
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
@RequestMapping("/api/admin/notifications")
public class AdminNotificationController {

    private final AdminNotificationService adminNotificationService;

    public AdminNotificationController(AdminNotificationService adminNotificationService) {
        this.adminNotificationService = adminNotificationService;
    }

    @SkipApiResponseWrapper
    @GetMapping
    public AdminNotificationsResponse getNotifications(@RequestParam(defaultValue = "15") int limit) {
        return adminNotificationService.getNotifications(limit);
    }

    @SkipApiResponseWrapper
    @PostMapping("/mark-read")
    public void markAllRead() {
        adminNotificationService.markAllAsRead();
    }
}
