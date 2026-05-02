package com.aarah.backend.product.dto;

import java.util.List;

/**
 * Storefront product detail by slug, including media and variants.
 */
public class StorefrontProductDetailResponse {

    private ProductResponse product;
    private List<ProductSizeResponse> variants;
    private List<ProductImageResponse> images;

    /**
     * @param product  summary card fields
     * @param variants size/color/stock rows
     * @param images   gallery
     */
    public StorefrontProductDetailResponse(ProductResponse product,
                                           List<ProductSizeResponse> variants,
                                           List<ProductImageResponse> images) {
        this.product = product;
        this.variants = variants;
        this.images = images;
    }

    public ProductResponse getProduct() {
        return product;
    }

    public List<ProductSizeResponse> getVariants() {
        return variants;
    }

    public List<ProductImageResponse> getImages() {
        return images;
    }
}
