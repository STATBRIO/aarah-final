package com.aarah.backend.review.dto;

import com.aarah.backend.review.enums.ReviewStatus;

import java.time.LocalDateTime;

/**
 * Review row for admin or user.
 */
public class ReviewResponse {

    private Long id;
    private Long userId;
    private Long productId;
    private int rating;
    private String comment;
    private ReviewStatus status;
    private LocalDateTime createdAt;

    /** Set when an admin has moderated the review. */
    private Long moderatedByUserId;
    private String moderatedByName;
    private LocalDateTime moderatedAt;

    /** Populated for admin moderation list when user is loaded. */
    private String reviewerName;
    private String reviewerEmail;
    private String productName;
    private String productSlug;

    public ReviewResponse() {
    }

    public ReviewResponse(Long id, Long userId, Long productId, int rating, String comment,
                          ReviewStatus status, LocalDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.productId = productId;
        this.rating = rating;
        this.comment = comment;
        this.status = status;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getProductId() {
        return productId;
    }

    public int getRating() {
        return rating;
    }

    public String getComment() {
        return comment;
    }

    public ReviewStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public Long getModeratedByUserId() {
        return moderatedByUserId;
    }

    public void setModeratedByUserId(Long moderatedByUserId) {
        this.moderatedByUserId = moderatedByUserId;
    }

    public String getModeratedByName() {
        return moderatedByName;
    }

    public void setModeratedByName(String moderatedByName) {
        this.moderatedByName = moderatedByName;
    }

    public LocalDateTime getModeratedAt() {
        return moderatedAt;
    }

    public void setModeratedAt(LocalDateTime moderatedAt) {
        this.moderatedAt = moderatedAt;
    }

    public String getReviewerName() {
        return reviewerName;
    }

    public void setReviewerName(String reviewerName) {
        this.reviewerName = reviewerName;
    }

    public String getReviewerEmail() {
        return reviewerEmail;
    }

    public void setReviewerEmail(String reviewerEmail) {
        this.reviewerEmail = reviewerEmail;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getProductSlug() {
        return productSlug;
    }

    public void setProductSlug(String productSlug) {
        this.productSlug = productSlug;
    }
}
