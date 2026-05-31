package com.aarah.backend.media.service;

import org.springframework.stereotype.Service;

/**
 * Builds storefront-facing media URLs (never exposes raw storage provider URLs).
 */
@Service
public class ProductMediaUrlService {

    private static final String PRODUCT_IMAGE_PATH = "/api/storefront/media/products/";

    public String productImageUrl(Long imageId) {
        if (imageId == null) {
            return null;
        }
        return PRODUCT_IMAGE_PATH + imageId;
    }
}
