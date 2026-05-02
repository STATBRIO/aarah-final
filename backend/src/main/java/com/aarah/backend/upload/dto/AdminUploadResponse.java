package com.aarah.backend.upload.dto;

/**
 * Admin multipart upload result (local storage URL path).
 */
public class AdminUploadResponse {

    private final boolean success;
    private final String url;

    public AdminUploadResponse(boolean success, String url) {
        this.success = success;
        this.url = url;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getUrl() {
        return url;
    }
}
