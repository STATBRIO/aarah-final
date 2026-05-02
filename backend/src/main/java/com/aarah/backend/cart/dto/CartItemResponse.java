package com.aarah.backend.cart.dto;

import java.math.BigDecimal;

/**
 * DTO representing a single item inside the cart.
 *
 * <p>
 * This object contains all information required by the frontend
 * to render cart items without making additional API calls.
 */
public class CartItemResponse {

    /**
     * Cart item ID.
     */
    private Long id;

    /**
     * Product ID.
     */
    private Long productId;

    /**
     * SEO-friendly slug used for product URLs.
     */
    private String productSlug;

    /**
     * Product name.
     */
    private String productName;

    /**
     * Variant id ({@code ProductSize}).
     */
    private Long variantId;

    /**
     * Product size (S, M, L, XL).
     */
    private String size;

    /**
     * Variant color if any.
     */
    private String color;

    /**
     * Unit price (effective).
     */
    private BigDecimal price;

    /**
     * Quantity selected by user.
     */
    private Integer quantity;

    /**
     * Thumbnail image URL used in cart display.
     */
    private String thumbnailImage;
    /**
     * Alias for storefront clients expecting {@code image}.
     * Kept alongside {@code thumbnailImage} for backward compatibility.
     */
    private String image;

    public CartItemResponse(Long id,
                            Long variantId,
                            Long productId,
                            String productSlug,
                            String productName,
                            String size,
                            String color,
                            BigDecimal price,
                            Integer quantity,
                            String thumbnailImage) {

        this.id = id;
        this.variantId = variantId;
        this.productId = productId;
        this.productSlug = productSlug;
        this.productName = productName;
        this.size = size;
        this.color = color;
        this.price = price;
        this.quantity = quantity;
        this.thumbnailImage = thumbnailImage;
        this.image = thumbnailImage;
    }

    public Long getId() {
        return id;
    }

    public Long getProductId() {
        return productId;
    }

    public String getProductSlug() {
        return productSlug;
    }

    public String getProductName() {
        return productName;
    }

    public Long getVariantId() {
        return variantId;
    }

    public String getSize() {
        return size;
    }

    public String getColor() {
        return color;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public String getThumbnailImage() {
        return thumbnailImage;
    }

    public String getImage() {
        return image;
    }
}