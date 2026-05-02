package com.aarah.backend.content.repository;

import com.aarah.backend.content.entity.InstagramPost;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Instagram feed tiles.
 */
public interface InstagramPostRepository extends JpaRepository<InstagramPost, Long> {

    List<InstagramPost> findByActiveIsTrueOrderBySortOrderAsc();
}
