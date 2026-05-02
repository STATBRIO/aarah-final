package com.aarah.backend.admin.dto;

/**
 * Single admin notification payload for sidebar UI.
 */
public class AdminNotificationItemResponse {

    private String id;
    private String title;
    private String message;
    private String type;
    private String createdAt;
    private boolean read;
    private String referenceId;

    public AdminNotificationItemResponse(String id,
                                         String title,
                                         String message,
                                         String type,
                                         String createdAt,
                                         boolean read,
                                         String referenceId) {
        this.id = id;
        this.title = title;
        this.message = message;
        this.type = type;
        this.createdAt = createdAt;
        this.read = read;
        this.referenceId = referenceId;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }

    public String getType() {
        return type;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public boolean isRead() {
        return read;
    }

    public String getReferenceId() {
        return referenceId;
    }
}
