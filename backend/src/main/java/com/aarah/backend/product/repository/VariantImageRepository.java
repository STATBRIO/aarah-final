package com.aarah.backend.product.repository;

import com.aarah.backend.product.entity.VariantImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Repository for variant-level images.
 */
public interface VariantImageRepository extends JpaRepository<VariantImage, Long> {

    List<VariantImage> findByVariantIdOrderByDisplayOrderAscIdAsc(Long variantId);

    List<VariantImage> findByVariantIdIn(List<Long> variantIds);

    boolean existsByVariantIdAndIsPrimaryTrue(Long variantId);
}
