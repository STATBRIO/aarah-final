package com.aarah.backend.admin.service;

import com.aarah.backend.admin.dto.AdminNotificationsResponse;

/**
 * Admin notifications operations.
 */
public interface AdminNotificationService {

    /**
     * Returns latest notifications and total unread count.
     *
     * @param limit max notification rows to return
     * @return frontend response payload
     */
    AdminNotificationsResponse getNotifications(int limit);

    /**
     * Marks all unread notifications as read.
     */
    void markAllAsRead();
}
