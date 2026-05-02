package com.aarah.backend.admin.service.impl;

import com.aarah.backend.admin.dto.AdminNotificationItemResponse;
import com.aarah.backend.admin.dto.AdminNotificationsResponse;
import com.aarah.backend.admin.entity.AdminNotification;
import com.aarah.backend.admin.repository.AdminNotificationRepository;
import com.aarah.backend.admin.service.AdminNotificationService;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Default implementation for admin notifications.
 */
@Service
public class AdminNotificationServiceImpl implements AdminNotificationService {

    private static final int DEFAULT_LIMIT = 15;
    private static final int MAX_LIMIT = 100;

    private final AdminNotificationRepository adminNotificationRepository;

    public AdminNotificationServiceImpl(AdminNotificationRepository adminNotificationRepository) {
        this.adminNotificationRepository = adminNotificationRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public AdminNotificationsResponse getNotifications(int limit) {
        int safeLimit = normalizeLimit(limit);

        List<AdminNotification> rows = adminNotificationRepository.findAllByOrderByCreatedAtDesc(
                PageRequest.of(0, safeLimit)
        );

        List<AdminNotificationItemResponse> notifications = rows.stream()
                .map(this::toItemResponse)
                .toList();

        long unreadCount = adminNotificationRepository.countByReadFalse();
        return new AdminNotificationsResponse(notifications, unreadCount);
    }

    @Override
    @Transactional
    public void markAllAsRead() {
        adminNotificationRepository.markAllUnreadAsRead();
    }

    private int normalizeLimit(int limit) {
        if (limit <= 0) {
            return DEFAULT_LIMIT;
        }
        return Math.min(limit, MAX_LIMIT);
    }

    private AdminNotificationItemResponse toItemResponse(AdminNotification row) {
        return new AdminNotificationItemResponse(
                String.valueOf(row.getId()),
                row.getTitle(),
                row.getMessage(),
                row.getType(),
                row.getCreatedAt() == null ? null : row.getCreatedAt().toString(),
                row.isRead(),
                row.getReferenceId()
        );
    }
}
