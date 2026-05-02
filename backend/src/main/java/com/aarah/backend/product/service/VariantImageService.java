package com.aarah.backend.product.service;

import com.aarah.backend.product.dto.VariantImageRequest;
import com.aarah.backend.product.dto.VariantImageResponse;

import java.util.List;

/**
 * Service for variant-level image operations.
 */
public interface VariantImageService {

    VariantImageResponse addVariantImage(Long variantId, VariantImageRequest request);

    List<VariantImageResponse> getVariantImages(Long variantId);
}
