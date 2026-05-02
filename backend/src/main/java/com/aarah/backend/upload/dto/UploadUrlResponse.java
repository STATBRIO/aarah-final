package com.aarah.backend.upload.dto;

/**
 * Public URL for an uploaded object.
 */
public class UploadUrlResponse {

    private String url;

    public UploadUrlResponse(String url) {
        this.url = url;
    }

    public String getUrl() {
        return url;
    }
}
