package com.aarah.backend.product.mapper;

import com.aarah.backend.product.dto.ProductSizeRequest;
import com.aarah.backend.product.dto.ProductSizeResponse;
import com.aarah.backend.product.entity.Product;
import com.aarah.backend.product.entity.ProductSize;

/**
 * Maps product variant rows to DTOs.
 */
public final class ProductSizeMapper {

    private ProductSizeMapper() {
    }

    /**
     * @param request creation/update payload
     * @param product parent product
     * @return unsaved entity
     */
    public static ProductSize toEntity(ProductSizeRequest request, Product product) {

        ProductSize size = new ProductSize();

        size.setProduct(product);
        size.setSize(request.getSize());
        size.setStock(request.getStock());
        size.setColor(normalizeColor(request.getColor()));
        size.setVariantPrice(request.getVariantPrice());
        size.setIsActive(true);

        return size;
    }

    /**
     * @param size entity
     * @return API DTO
     */
    public static ProductSizeResponse toResponse(ProductSize size) {

        return new ProductSizeResponse(
                size.getId(),
                size.getProduct().getId(),
                size.getSize(),
                size.getColor(),
                size.getColorHex(),
                size.getSku(),
                size.getVariantPrice(),
                size.getStock(),
                size.getIsActive(),
                java.util.List.of()
        );
    }

    /**
     * @param color raw color from request
     * @return stored color key (never null)
     */
    public static String normalizeColor(String color) {
        if (color == null || color.isBlank()) {
            return "";
        }
        return color.trim();
    }
}
