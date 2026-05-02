package com.aarah.backend.product.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Create/update payload for variant image.
 */
public class VariantImageRequest {

    @NotBlank(message = "Image URL is required")
    private String imageUrl;

    private Boolean isPrimary = false;

    private Integer displayOrder = 0;

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public Boolean getIsPrimary() {
        return isPrimary;
    }

    public void setIsPrimary(Boolean primary) {
        isPrimary = primary;
    }

    public Integer getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(Integer displayOrder) {
        this.displayOrder = displayOrder;
    }
}
