package com.aarah.backend.product.repository;

import com.aarah.backend.product.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository interface responsible for database operations
 * related to Product entity.
 *
 * <p>
 * This interface extends JpaRepository which provides
 * built-in CRUD operations such as:
 *
 * save()
 * findById()
 * findAll()
 * delete()
 *
 * Spring Data JPA automatically implements this interface
 * at runtime.
 */
@Repository
public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    /**
     * Fetch product variants eagerly for paged specification queries (storefront list).
     */
    @Override
    @EntityGraph(attributePaths = {"sizes"})
    Page<Product> findAll(Specification<Product> spec, Pageable pageable);

    /**
     * Finds a product using its SEO slug.
     *
     * Example:
     * slug = "maternity-cotton-gown"
     *
     * @param slug product slug
     * @return optional product
     */
    Optional<Product> findBySlug(String slug);

    /**
     * Checks whether a product with the given slug already exists.
     *
     * This helps prevent duplicate product URLs.
     *
     * @param slug product slug
     * @return true if exists
     */
    boolean existsBySlug(String slug);

    /**
     * Retrieves all active products.
     *
     * @return list of active products
     */
    List<Product> findByIsActiveTrue();

    /**
     * Retrieves all active products and finds by id as well so USER can access it.
     *
     * @return list of active products
     */
    Optional<Product> findByIdAndIsActiveTrue(Long id);

    /**
     * Retrieves all best seller products.
     *
     * Only active products should be returned.
     *
     * @return list of best seller products
     */
    List<Product> findByIsBestSellerTrueAndIsActiveTrue();

    /**
     * Retrieves all new arrival products.
     *
     * Only active products should be returned.
     *
     * @return list of new arrival products
     */
    List<Product> findByIsNewArrivalTrueAndIsActiveTrue();

    List<Product> findByCategoryId(Long categoryId);

    /**
     * Distinct non-empty fabrics from active products.
     *
     * @return fabrics
     */
    @Query("""
            select distinct p.fabric from Product p
            where p.isActive = true and p.fabric is not null and trim(p.fabric) <> ''
            order by p.fabric asc
            """)
    List<String> findDistinctActiveFabrics();

    @Query("SELECT COUNT(p) FROM Product p WHERE p.category.id = :categoryId")
    long countByCategoryId(@Param("categoryId") Long categoryId);
}