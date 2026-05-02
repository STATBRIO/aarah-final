package com.aarah.backend.product.service;

import com.aarah.backend.product.dto.AdminProductResponse;
import com.aarah.backend.product.dto.AdminProductCreateRequest;
import com.aarah.backend.product.dto.ProductRequest;
import com.aarah.backend.product.dto.ProductResponse;
import com.aarah.backend.product.dto.StorefrontProductDetailResponse;
import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Service interface responsible for product-related business logic.
 *
 * <p>
 * This layer sits between controllers and repositories and ensures
 * that business rules are properly enforced before interacting with
 * the database.
 */
public interface ProductService {

    /**
     * Creates a new product.
     *
     * <p>
     * Only admins will be allowed to create products.
     *
     * @param request product creation request
     * @return created product response
     */
    ProductResponse createProduct(ProductRequest request);

    /**
     * Creates product + variants + images + SEO in one request.
     */
    ProductResponse createFullProduct(AdminProductCreateRequest request);
    ProductResponse updateFullProduct(AdminProductCreateRequest request);

    /**
     * Updates an existing product.
     *
     * @param id product ID
     * @param request updated product details
     * @return updated product response
     */
    ProductResponse updateProduct(Long id, ProductRequest request);

    /**
     * Retrieves a product by its ID.
     *
     * @param id product ID
     * @return product response
     */
    ProductResponse getProduct(Long id);

    /**
     * Retrieves all products.
     *
     * Used for product listing pages.
     *
     * @return list of products
     */
    List<ProductResponse> getAllProducts();

    /**
     * Retrieves best seller products.
     *
     * Used for homepage "Best Sellers" section.
     *
     * @return list of best seller products
     */
    List<ProductResponse> getBestSellerProducts();

    /**
     * Retrieves new arrival products.
     *
     * Used for homepage "New Arrivals" section.
     *
     * @return list of new arrival products
     */
    List<ProductResponse> getNewArrivalProducts();

    /**
     * Soft deletes a product.
     *
     * Instead of removing the product from database,
     * it will simply mark the product as inactive.
     *
     * @param id product ID
     */
    void deleteProduct(Long id);

    /**
     * Storefront catalog listing with filters and pagination.
     *
     * @param category   category slug
     * @param search     text search
     * @param sortBy     sort key
     * @param size       variant size filter
     * @param fabric     fabric filter
     * @param page       zero-based page
     * @param pageSize   page size
     * @return page of summaries
     */
    Page<ProductResponse> storefrontProducts(String category, String search, String sortBy,
                                              String size, String fabric, Boolean bestSeller,
                                              Boolean newArrival, int page, int pageSize);

    /**
     * Storefront PDP payload for an active product.
     *
     * @param slug product slug
     * @return detail DTO
     */
    StorefrontProductDetailResponse getStorefrontProductBySlug(String slug);

    /**
     * Admin listing including inactive products.
     *
     * @return all rows
     */
    List<AdminProductResponse> listAllProductsForAdmin(Long categoryId);
    AdminProductResponse getAdminProduct(Long id);
    ProductResponse patchProduct(com.aarah.backend.product.dto.ProductPatchRequest request);
}