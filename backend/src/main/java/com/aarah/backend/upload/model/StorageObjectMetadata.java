package com.aarah.backend.upload.model;

/**
 * Metadata for a stored object (local disk or S3-compatible).
 */
public record StorageObjectMetadata(
        String storageKey,
        String contentType,
        long contentLength,
        String eTag
) {
}
