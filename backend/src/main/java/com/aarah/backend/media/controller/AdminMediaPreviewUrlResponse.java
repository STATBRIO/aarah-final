package com.aarah.backend.media.controller;

/**
 * Signed admin preview URL for a storage key.
 */
public class AdminMediaPreviewUrlResponse {

    private final String storageKey;
    private final String mediaUrl;

    public AdminMediaPreviewUrlResponse(String storageKey, String mediaUrl) {
        this.storageKey = storageKey;
        this.mediaUrl = mediaUrl;
    }

    public String getStorageKey() {
        return storageKey;
    }

    public String getMediaUrl() {
        return mediaUrl;
    }
}
