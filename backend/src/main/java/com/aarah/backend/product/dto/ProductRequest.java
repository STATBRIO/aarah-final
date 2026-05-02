package com.aarah.backend.product.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * DTO used when creating or updating a product (catalog metadata only).
 * Pricing and color are set per variant via {@link ProductSizeRequest}.
 */
public class ProductRequest {

    @NotBlank(message = "Product name is required")
    private String name;

    private String description;

    private String fabric;

    @NotNull(message = "Category is required")
    private Long categoryId;

    private Boolean isBestSeller;

    private Boolean isNewArrival;

    private Double rating;

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getFabric() {
        return fabric;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setFabric(String fabric) {
        this.fabric = fabric;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public Boolean getBestSeller() {
        return isBestSeller;
    }

    public void setBestSeller(Boolean bestSeller) {
        isBestSeller = bestSeller;
    }

    public Boolean getNewArrival() {
        return isNewArrival;
    }

    public void setNewArrival(Boolean newArrival) {
        isNewArrival = newArrival;
    }

    public Double getRating() {
        return rating;
    }

    public void setRating(Double rating) {
        this.rating = rating;
    }
}
