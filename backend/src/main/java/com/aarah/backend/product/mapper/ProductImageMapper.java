package com.aarah.backend.product.mapper;

import com.aarah.backend.product.dto.ProductImageRequest;
import com.aarah.backend.product.dto.ProductImageResponse;
import com.aarah.backend.product.entity.Product;
import com.aarah.backend.product.entity.ProductImage;

/**
 * Utility class responsible for converting
 * ProductImage entities to DTOs and vice versa.
 *
 * <p>
 * This helps maintain clean separation between
 * API models and database entities.
 */
public class ProductImageMapper {

    /**
     * Converts ProductImageRequest DTO to ProductImage entity.
     *
     * @param request product image request
     * @param product product entity
     * @return ProductImage entity
     */
    public static ProductImage toEntity(ProductImageRequest request, Product product) {

        ProductImage image = new ProductImage();

        image.setProduct(product);
        image.setImageUrl(request.getImageUrl());
        image.setIsPrimary(request.getIsPrimary());
        image.setDisplayOrder(request.getDisplayOrder());

        return image;
    }

    /**
     * Converts ProductImage entity to ProductImageResponse DTO.
     *
     * @param image product image entity
     * @return response DTO
     */
    public static ProductImageResponse toResponse(ProductImage image) {

        return new ProductImageResponse(
                image.getId(),
                image.getImageUrl(),
                image.getIsPrimary(),
                image.getDisplayOrder()
        );
    }
}