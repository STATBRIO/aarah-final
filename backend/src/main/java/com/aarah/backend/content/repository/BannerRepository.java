package com.aarah.backend.content.repository;

import com.aarah.backend.content.entity.Banner;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Banners.
 */
public interface BannerRepository extends JpaRepository<Banner, Long> {

    List<Banner> findByActiveIsTrueOrderBySortOrderAsc();

    List<Banner> findByActiveIsTrueAndPositionOrderBySortOrderAsc(String position);
}
