package com.aarah.backend.upload.service;

import com.aarah.backend.upload.model.StoredObject;
import com.aarah.backend.upload.model.StorageObjectMetadata;
import com.aarah.backend.upload.model.StorageObjectStream;
import org.springframework.web.multipart.MultipartFile;

/**
 * Abstraction for admin media uploads (local disk or S3-compatible object storage).
 */
public interface StorageService {

    /**
     * Validates, stores, and returns metadata for the uploaded file.
     *
     * @param file    multipart upload
     * @param context upload context hint (product, banner, category, etc.)
     * @return stored object metadata including canonical storage key
     */
    StoredObject store(MultipartFile file, String context);

    /**
     * Opens a streaming read handle for the given storage key or legacy local path ({@code /uploads/...}).
     */
    StorageObjectStream openStream(String storageKey);

    /**
     * Returns object metadata without opening a full stream body.
     */
    StorageObjectMetadata getMetadata(String storageKey);

    /**
     * Whether the object exists at the given key/path.
     */
    boolean exists(String storageKey);

    /**
     * Deletes the backing object when {@code urlOrKey} is managed by this provider.
     */
    void deleteIfManaged(String urlOrKey);

    /**
     * Whether this URL/key refers to an object owned and deletable by the active storage provider.
     */
    boolean isManagedUrl(String urlOrKey);

    /**
     * Provider label for diagnostics ({@code local} or {@code s3}).
     */
    String providerName();
}
