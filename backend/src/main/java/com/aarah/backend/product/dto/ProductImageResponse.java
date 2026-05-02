package com.aarah.backend.product.dto;

/**
 * DTO returned when retrieving product images.
 *
 * <p>
 * This is used by the frontend to render
 * product galleries and thumbnails.
 */
public class ProductImageResponse {

    private Long id;
    private String imageUrl;
    private Boolean isPrimary;
    private Integer displayOrder;

    public ProductImageResponse(Long id,
                                String imageUrl,
                                Boolean isPrimary,
                                Integer displayOrder) {

        this.id = id;
        this.imageUrl = imageUrl;
        this.isPrimary = isPrimary;
        this.displayOrder = displayOrder;
    }

    public Long getId() {
        return id;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public Boolean getIsPrimary() {
        return isPrimary;
    }

    public Integer getDisplayOrder() {
        return displayOrder;
    }
}