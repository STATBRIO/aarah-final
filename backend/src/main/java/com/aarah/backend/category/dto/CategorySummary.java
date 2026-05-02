package com.aarah.backend.category.dto;

/**
 * Lightweight DTO used inside product responses.
 */
public class CategorySummary {

    private Long id;
    private String name;
    private String slug;

    public CategorySummary(Long id, String name, String slug) {
        this.id = id;
        this.name = name;
        this.slug = slug;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getSlug() {
        return slug;
    }
}