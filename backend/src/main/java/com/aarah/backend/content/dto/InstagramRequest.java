package com.aarah.backend.content.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Create instagram tile.
 */
public class InstagramRequest {

    @NotBlank
    private String imageUrl;
    private String permalink;
    private String caption;
    private Integer sortOrder;

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getPermalink() {
        return permalink;
    }

    public void setPermalink(String permalink) {
        this.permalink = permalink;
    }

    public String getCaption() {
        return caption;
    }

    public void setCaption(String caption) {
        this.caption = caption;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }
}
