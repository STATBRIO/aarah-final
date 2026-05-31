package com.aarah.backend.upload.dto;

/**
 * Admin multipart upload result.
 *
 * <p>{@code storageKey} is persisted to the database. {@code mediaUrl} and {@code previewUrl}
 * are browser-renderable backend proxy paths only.
 */
public class AdminUploadResponse {

    private final boolean success;
    private final String storageKey;
    private final String mediaUrl;
    private final String previewUrl;

    public AdminUploadResponse(boolean success, String storageKey, String mediaUrl, String previewUrl) {
        this.success = success;
        this.storageKey = storageKey;
        this.mediaUrl = mediaUrl;
        this.previewUrl = previewUrl;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getStorageKey() {
        return storageKey;
    }

    public String getMediaUrl() {
        return mediaUrl;
    }

    public String getPreviewUrl() {
        return previewUrl;
    }
}
