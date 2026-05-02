package com.aarah.backend.favorite.dto;

/**
 * Created favorite id.
 */
public class FavoriteResponse {

    private Long id;

    public FavoriteResponse(Long id) {
        this.id = id;
    }

    public Long getId() {
        return id;
    }
}
