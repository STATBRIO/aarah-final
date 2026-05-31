package com.aarah.backend.upload.model;

/**
 * Result of a successful media store operation.
 */
public record StoredObject(
        String storageKey,
        String publicUrl,
        String contentType,
        long sizeBytes
) {
}
