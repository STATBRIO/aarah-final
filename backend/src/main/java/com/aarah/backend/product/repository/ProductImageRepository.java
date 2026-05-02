package com.aarah.backend.product.repository;

import com.aarah.backend.product.entity.ProductImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Repository interface for managing ProductImage entities.
 *
 * <p>
 * Extends JpaRepository to provide standard CRUD operations.
 * Additional custom query methods are defined for product-specific
 * image retrieval.
 */
public interface ProductImageRepository extends JpaRepository<ProductImage, Long> {

    /**
     * Retrieves all images associated with a specific product.
     *
     * @param productId product ID
     * @return list of product images
     */
    List<ProductImage> findByProductId(Long productId);

    /**
     * Retrieves the primary image for a product.
     *
     * Used for product thumbnails in product listing,
     * cart, wishlist, and order history.
     *
     * @param productId product ID
     * @return primary product image
     */
    Optional<ProductImage> findByProductIdAndIsPrimaryTrue(Long productId);

    /**
     * Checks whether a product already has a primary image.
     *
     * Used to ensure that only one image per product
     * is marked as primary.
     *
     * @param productId product ID
     * @return true if primary image exists
     */
    boolean existsByProductIdAndIsPrimaryTrue(Long productId);

    /**
     * Retrieves primary images for multiple products.
     *
     * Used for cart and product listing to avoid
     * N+1 query problems.
     */
    List<ProductImage> findByProductIdInAndIsPrimaryTrue(List<Long> productIds);

    /**
     * Retrieves all images for multiple products.
     * Used as cart fallback when a product has no primary image.
     */
    List<ProductImage> findByProductIdIn(List<Long> productIds);
}