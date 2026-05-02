package com.aarah.backend.category.dto;

import jakarta.validation.constraints.NotBlank;


/**
 * DTO used when creating or updating a category.
 *
 * This class represents the request payload received
 * from the client (admin panel).
 */
public class CategoryRequest {
    public CategoryRequest(String name, String description, Long parentId) {
        this.name = name;
        this.description = description;
        this.parentId = parentId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    /**
     * Name of the category.
     * Must not be blank.
     */
    @NotBlank
    private String name;

    /**
     * Optional description for the category.
     */
    private String description;

    /**
     * Optional parent category ID.
     * Used for creating sub-categories.
     */
    private Long parentId;
}