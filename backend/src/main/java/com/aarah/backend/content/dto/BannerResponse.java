package com.aarah.backend.content.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;

/**
 * Banner payload (JSON uses {@code buttonLink} / {@code isActive}; legacy {@code linkUrl}/{@code active} retained on object).
 */
public class BannerResponse {

    private Long id;
    private String title;
    private String subtitle;
    private String buttonText;
    private String imageUrl;
    private String videoUrl;
    private String position;
    private Integer sortOrder;
    private String linkUrl;
    private boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public BannerResponse(Long id, String title, String subtitle, String buttonText,
                          String imageUrl, String videoUrl, String position,
                          Integer sortOrder, String linkUrl, boolean active,
                          LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.title = title;
        this.subtitle = subtitle;
        this.buttonText = buttonText;
        this.imageUrl = imageUrl;
        this.videoUrl = videoUrl;
        this.position = position;
        this.sortOrder = sortOrder;
        this.linkUrl = linkUrl;
        this.active = active;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getSubtitle() {
        return subtitle;
    }

    public String getButtonText() {
        return buttonText;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public String getVideoUrl() {
        return videoUrl;
    }

    public String getPosition() {
        return position;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    /**
     * Legacy accessor; omitted from JSON when {@link #getButtonLink()} is used for serialization.
     */
    @JsonIgnore
    public String getLinkUrl() {
        return linkUrl;
    }

    @JsonProperty("buttonLink")
    public String getButtonLink() {
        return linkUrl;
    }

    @JsonIgnore
    public boolean isActive() {
        return active;
    }

    @JsonProperty("isActive")
    public boolean getIsActive() {
        return active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
