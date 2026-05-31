package com.aarah.backend.media.service;

import com.aarah.backend.product.entity.ProductImage;
import com.aarah.backend.upload.config.StorageProperties;
import com.aarah.backend.upload.util.MediaReferenceResolver;
import com.aarah.backend.upload.util.MediaReferenceResolver.ResolvedReference;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Builds browser-renderable media URLs for admin UI and upload responses.
 */
@Service
public class AdminMediaUrlService {

    private final ProductMediaUrlService productMediaUrlService;
    private final AdminMediaPreviewService adminMediaPreviewService;
    private final StorageProperties storageProperties;
    private final String publicBaseUrl;

    public AdminMediaUrlService(ProductMediaUrlService productMediaUrlService,
                                AdminMediaPreviewService adminMediaPreviewService,
                                StorageProperties storageProperties,
                                @Value("${app.public-base-url:http://localhost:8080}") String publicBaseUrl) {
        this.productMediaUrlService = productMediaUrlService;
        this.adminMediaPreviewService = adminMediaPreviewService;
        this.storageProperties = storageProperties;
        this.publicBaseUrl = publicBaseUrl;
    }

    /**
     * Renderable URL for a persisted product image row.
     */
    public String productImageMediaUrl(ProductImage image) {
        if (image == null || image.getId() == null) {
            return null;
        }
        return productMediaUrlService.productImageUrl(image.getId());
    }

    /**
     * Renderable URL for a storage reference (upload preview or unsaved admin form state).
     */
    public String previewMediaUrl(String storageReference) {
        if (storageReference == null || storageReference.isBlank()) {
            return null;
        }
        ResolvedReference resolved = MediaReferenceResolver.resolve(
                storageReference,
                storageProperties,
                publicBaseUrl);

        return switch (resolved.type()) {
            case EXTERNAL_URL -> resolved.value();
            case LEGACY_LOCAL -> legacyLocalMediaUrl(resolved.value());
            case STORAGE_KEY, LEGACY_MANAGED_URL -> adminMediaPreviewService.previewPath(resolved.storageKey());
        };
    }

    /**
     * Prefer persisted product image endpoint; fall back to signed preview for raw storage refs.
     */
    public String resolveProductImageMediaUrl(ProductImage image) {
        if (image == null) {
            return null;
        }
        if (image.getId() != null) {
            return productMediaUrlService.productImageUrl(image.getId());
        }
        return previewMediaUrl(image.getImageUrl());
    }

    private String legacyLocalMediaUrl(String reference) {
        String trimmed = reference.trim();
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return trimmed;
        }
        if (trimmed.startsWith("/uploads/")) {
            return trimmed;
        }
        return adminMediaPreviewService.previewPath(
                MediaReferenceResolver.resolve(trimmed, storageProperties, publicBaseUrl).storageKey());
    }
}
