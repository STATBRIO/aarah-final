package com.aarah.backend.product.dto;

/**
 * DTO returned when retrieving product images.
 *
 * <p>{@code imageUrl} holds the persisted storage reference (key or legacy URL).
 * {@code mediaUrl} is the browser-renderable backend proxy path.
 */
public class ProductImageResponse {

    private Long id;
    private String imageUrl;
    private String mediaUrl;
    private Boolean isPrimary;
    private Integer displayOrder;

    public ProductImageResponse(Long id,
                                String imageUrl,
                                Boolean isPrimary,
                                Integer displayOrder) {
        this(id, imageUrl, imageUrl, isPrimary, displayOrder);
    }

    public ProductImageResponse(Long id,
                                String imageUrl,
                                String mediaUrl,
                                Boolean isPrimary,
                                Integer displayOrder) {
        this.id = id;
        this.imageUrl = imageUrl;
        this.mediaUrl = mediaUrl;
        this.isPrimary = isPrimary;
        this.displayOrder = displayOrder;
    }

    public Long getId() {
        return id;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public String getMediaUrl() {
        return mediaUrl;
    }

    public Boolean getIsPrimary() {
        return isPrimary;
    }

    public Integer getDisplayOrder() {
        return displayOrder;
    }
}
