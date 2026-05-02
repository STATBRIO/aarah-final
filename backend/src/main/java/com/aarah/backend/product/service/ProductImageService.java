package com.aarah.backend.product.service;

import com.aarah.backend.product.dto.ProductImageRequest;
import com.aarah.backend.product.dto.ProductImageResponse;

import java.util.List;

/**
 * Service interface responsible for managing
 * product images.
 *
 * <p>
 * This service allows admins to upload images
 * for products and allows the frontend to
 * retrieve product galleries.
 */
public interface ProductImageService {

    /**
     * Adds a new image to a product.
     *
     * <p>
     * Example use case:
     * Admin uploads images for a newly created product.
     *
     * @param productId product ID
     * @param request image request
     * @return created product image
     */
    ProductImageResponse addProductImage(Long productId, ProductImageRequest request);

    /**
     * Retrieves all images for a product.
     *
     * <p>
     * Used by the product details page to render
     * image galleries.
     *
     * @param productId product ID
     * @return list of product images
     */
    List<ProductImageResponse> getProductImages(Long productId);

    /**
     * Deletes a product image.
     *
     * <p>
     * Typically used by admin when removing
     * incorrect or outdated images.
     *
     * @param imageId image ID
     */
    void deleteProductImage(Long imageId);
}