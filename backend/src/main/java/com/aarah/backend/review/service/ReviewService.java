package com.aarah.backend.review.service;

import com.aarah.backend.review.dto.ReviewCreateRequest;
import com.aarah.backend.review.dto.ReviewResponse;
import com.aarah.backend.review.enums.ReviewStatus;

import java.util.List;

/**
 * Review submission and moderation.
 */
public interface ReviewService {

    /**
     * Lists reviews for moderation for the given status (newest first).
     *
     * @param status required filter
     * @return non-null list (may be empty)
     */
    List<ReviewResponse> listForAdmin(ReviewStatus status);

    /**
     * Approves a pending review. {@link com.aarah.backend.exception.ConflictException} if already approved;
     * {@link com.aarah.backend.exception.BadRequestException} for invalid transitions.
     */
    ReviewResponse approve(Long id, Long moderatorUserId);

    /**
     * Rejects a pending review. {@link com.aarah.backend.exception.ConflictException} if already rejected;
     * {@link com.aarah.backend.exception.BadRequestException} for invalid transitions.
     */
    ReviewResponse reject(Long id, Long moderatorUserId);

    ReviewResponse create(Long userId, ReviewCreateRequest request);

    /**
     * Lists approved reviews for a product.
     *
     * @param productId product id
     * @return review list
     */
    List<ReviewResponse> listApprovedByProductId(Long productId);
}
