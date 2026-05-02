package com.aarah.backend.favorite.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Add to wishlist.
 */
public class FavoriteRequest {

    @NotNull
    private Long productId;

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }
}
