package com.aarah.backend.admin.controller;

import com.aarah.backend.exception.UnauthorizedException;
import com.aarah.backend.review.dto.AdminReviewListResponse;
import com.aarah.backend.review.dto.ReviewResponse;
import com.aarah.backend.review.enums.ReviewStatus;
import com.aarah.backend.review.service.ReviewService;
import com.aarah.backend.user.entity.User;
import com.aarah.backend.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * Review moderation.
 */
@RestController
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
@RequestMapping("/api/admin/reviews")
public class AdminReviewController {

    private static final Logger log = LoggerFactory.getLogger(AdminReviewController.class);

    private final ReviewService reviewService;
    private final UserRepository userRepository;

    public AdminReviewController(ReviewService reviewService, UserRepository userRepository) {
        this.reviewService = reviewService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public AdminReviewListResponse list(@RequestParam ReviewStatus status) {
        log.info("Admin reviews list requested status={}", status);
        var reviews = reviewService.listForAdmin(status);
        log.info("Admin reviews list status={} returnedCount={}", status, reviews.size());
        return new AdminReviewListResponse(reviews);
    }

    @PatchMapping("/{id}/approve")
    public ReviewResponse approve(@PathVariable Long id, Authentication authentication) {
        Long moderatorId = resolveModeratorUserId(authentication);
        return reviewService.approve(id, moderatorId);
    }

    @PatchMapping("/{id}/reject")
    public ReviewResponse reject(@PathVariable Long id, Authentication authentication) {
        Long moderatorId = resolveModeratorUserId(authentication);
        return reviewService.reject(id, moderatorId);
    }

    private Long resolveModeratorUserId(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            throw new UnauthorizedException("Authentication required");
        }
        return userRepository.findByEmail(authentication.getName())
                .map(User::getId)
                .orElseThrow(() -> new UnauthorizedException("Authenticated admin not found"));
    }
}
