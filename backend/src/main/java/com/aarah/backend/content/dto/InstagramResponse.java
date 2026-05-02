package com.aarah.backend.content.dto;

/**
 * Instagram tile.
 */
public class InstagramResponse {

    private Long id;
    private String imageUrl;
    private String permalink;
    private String caption;
    private Integer sortOrder;
    private boolean active;

    public InstagramResponse(Long id, String imageUrl, String permalink, String caption,
                             Integer sortOrder, boolean active) {
        this.id = id;
        this.imageUrl = imageUrl;
        this.permalink = permalink;
        this.caption = caption;
        this.sortOrder = sortOrder;
        this.active = active;
    }

    public Long getId() {
        return id;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public String getPermalink() {
        return permalink;
    }

    public String getCaption() {
        return caption;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public boolean isActive() {
        return active;
    }
}
