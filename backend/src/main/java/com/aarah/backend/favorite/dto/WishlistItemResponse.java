package com.aarah.backend.favorite.dto;

import java.math.BigDecimal;

/**
 * Item returned in storefront wishlist.
 */
public class WishlistItemResponse {

    private Long favoriteId;
    private Long productId;
    private String productName;
    private String productSlug;
    private String image;
    private BigDecimal price;
    private BigDecimal mrp;
    private Integer stock;

    public WishlistItemResponse(Long favoriteId,
                                Long productId,
                                String productName,
                                String productSlug,
                                String image,
                                BigDecimal price,
                                BigDecimal mrp,
                                Integer stock) {
        this.favoriteId = favoriteId;
        this.productId = productId;
        this.productName = productName;
        this.productSlug = productSlug;
        this.image = image;
        this.price = price;
        this.mrp = mrp;
        this.stock = stock;
    }

    public Long getFavoriteId() {
        return favoriteId;
    }

    public Long getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public String getProductSlug() {
        return productSlug;
    }

    public String getImage() {
        return image;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public BigDecimal getMrp() {
        return mrp;
    }

    public Integer getStock() {
        return stock;
    }
}
