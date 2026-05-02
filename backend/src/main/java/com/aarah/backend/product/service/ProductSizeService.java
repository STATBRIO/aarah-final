package com.aarah.backend.product.service;

import com.aarah.backend.product.dto.ProductSizeRequest;
import com.aarah.backend.product.dto.ProductSizeResponse;

import java.util.List;

/**
 * Service interface responsible for managing
 * product sizes and stock.
 *
 * <p>
 * This service ensures correct inventory handling
 * for products that have multiple sizes.
 */
public interface ProductSizeService {

    /**
     * Adds a new size for a product.
     *
     * Example:
     * Product → Maternity Gown
     * Size → M
     * Stock → 10
     *
     * @param productId product ID
     * @param request size request
     * @return created size
     */
    ProductSizeResponse addProductSize(Long productId, ProductSizeRequest request);

    /**
     * Retrieves all sizes for a product which is active
     * Used by USER
     * Used on product detail page when user
     * selects size before adding to cart.
     *
     * @param productId product ID
     * @return list of sizes
     */
    List<ProductSizeResponse> getProductSizes(Long productId);

    /**
     * Updates stock or size information.
     *
     * @param id size ID
     * @param request updated size request
     * @return updated size
     */
    ProductSizeResponse updateProductSize(Long id, ProductSizeRequest request);

    /**
     * Soft deletes a size.
     *
     * Example:
     * If XL is discontinued
     *
     * @param id size ID
     */
    void deleteProductSize(Long id);

    /**
     * Retrieves sizes for ADMIN APIs.
     * Admin can see sizes even if product is inactive.
     */
    List<ProductSizeResponse> getProductSizesForAdmin(Long productId);

    /**
     * Retrieves a product size by ID.
     *
     * <p>
     * This method is used by cart and checkout modules
     * to validate inventory before adding items.
     *
     * @param sizeId product size ID
     * @return product size response
     */
    ProductSizeResponse getProductSizeById(Long sizeId);

    /**
     * Retrieves an ACTIVE product size.
     *
     * <p>
     * This method validates that:
     * - the size exists
     * - the size is active
     * - the product is active
     * - stock is available
     *
     * Used by cart and checkout modules before adding items.
     *
     * @param sizeId product size ID
     * @return validated product size
     */
    ProductSizeResponse getActiveProductSize(Long sizeId);
}