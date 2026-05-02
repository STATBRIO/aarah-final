package com.aarah.backend.favorite.repository;

import com.aarah.backend.favorite.entity.Favorite;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

/**
 * Wishlist rows.
 */
public interface FavoriteRepository extends JpaRepository<Favorite, Long> {

    boolean existsByUser_IdAndProduct_Id(Long userId, Long productId);
    Optional<Favorite> findByUser_IdAndProduct_Id(Long userId, Long productId);

    /**
     * Returns wishlist rows for a user.
     *
     * @param userId user id
     * @return favorites
     */
    java.util.List<Favorite> findByUser_IdOrderByIdDesc(Long userId);
}
