package com.aarah.backend.favorite.service;

import com.aarah.backend.favorite.dto.FavoriteRequest;
import com.aarah.backend.favorite.dto.FavoriteResponse;
import com.aarah.backend.product.dto.ProductResponse;

/**
 * Wishlist operations.
 */
public interface FavoriteService {

    FavoriteResponse add(Long authenticatedUserId, FavoriteRequest request);
    void remove(Long userId, Long productId);

    /**
     * Lists current user's wishlist.
     *
     * @param userId authenticated user id
     * @return wishlist rows
     */
    java.util.List<ProductResponse> listByUser(Long userId);
}
