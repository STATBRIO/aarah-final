package com.aarah.backend.review.dto;

import java.util.Collections;
import java.util.List;

/**
 * Admin moderation list envelope (explicit {@code reviews} key for API contract).
 */
public class AdminReviewListResponse {

    private List<ReviewResponse> reviews;

    public AdminReviewListResponse() {
        this.reviews = Collections.emptyList();
    }

    public AdminReviewListResponse(List<ReviewResponse> reviews) {
        this.reviews = reviews != null ? reviews : Collections.emptyList();
    }

    public List<ReviewResponse> getReviews() {
        return reviews;
    }

    public void setReviews(List<ReviewResponse> reviews) {
        this.reviews = reviews != null ? reviews : Collections.emptyList();
    }
}
