package com.aarah.backend.product.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * DTO used when creating or updating a product image.
 *
 * <p>
 * This request is typically sent by the admin panel when
 * uploading images for a product.
 */
public class ProductImageRequest {

    /**
     * URL or file path of the product image.
     */
    @NotBlank(message = "Image URL is required")
    private String imageUrl;

    /**
     * Indicates if this image is the primary image
     * (thumbnail) for the product.
     */
    private Boolean isPrimary = false;

    /**
     * Determines the order of images in the gallery.
     */
    private Integer displayOrder;

    // -------- GETTERS AND SETTERS --------

    public String getImageUrl() {
        return imageUrl;
    }

    public Boolean getIsPrimary() {
        return isPrimary;
    }

    public Integer getDisplayOrder() {
        return displayOrder;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public void setIsPrimary(Boolean primary) {
        isPrimary = primary;
    }

    public void setDisplayOrder(Integer displayOrder) {
        this.displayOrder = displayOrder;
    }
}