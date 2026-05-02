package com.aarah.backend.product.repository;

import com.aarah.backend.product.entity.ProductSize;
import com.aarah.backend.product.enums.Size;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/**
 * Repository for ProductSize entity.
 */
public interface ProductSizeRepository extends JpaRepository<ProductSize, Long> {

    /**
     * Retrieves all sizes for a product (used by admin).
     */
    List<ProductSize> findByProductId(Long productId);

    /**
     * Checks if a size already exists for a product.
     */
    boolean existsByProductIdAndSize(Long productId, Size size);

    /**
     * Uniqueness for variants including color (empty string when not set).
     */
    boolean existsByProductIdAndSizeAndColor(Long productId, Size size, String color);

    /**
     * Retrieves active sizes for a product.
     *
     * @param productId product ID
     * @return list of sizes
     */
    List<ProductSize> findByProductIdAndIsActiveTrue(Long productId);

    /**
     * Distinct active size labels where stock exists.
     *
     * @return size names
     */
    @Query("""
            select distinct ps.size from ProductSize ps
            where ps.isActive = true and ps.stock > 0 and ps.product.isActive = true
            """)
    List<Size> findDistinctAvailableSizes();
}