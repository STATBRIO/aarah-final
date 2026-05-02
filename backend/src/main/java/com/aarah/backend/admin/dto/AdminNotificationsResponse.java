package com.aarah.backend.admin.dto;

import java.util.List;

/**
 * Sidebar notifications response for admin frontend.
 */
public class AdminNotificationsResponse {

    private List<AdminNotificationItemResponse> notifications;
    private long unreadCount;

    public AdminNotificationsResponse(List<AdminNotificationItemResponse> notifications, long unreadCount) {
        this.notifications = notifications;
        this.unreadCount = unreadCount;
    }

    public List<AdminNotificationItemResponse> getNotifications() {
        return notifications;
    }

    public long getUnreadCount() {
        return unreadCount;
    }
}
