package com.aarah.backend.user.controller;

import com.aarah.backend.review.dto.ReviewCreateRequest;
import com.aarah.backend.review.dto.ReviewResponse;
import com.aarah.backend.review.service.ReviewService;
import com.aarah.backend.user.entity.User;
import com.aarah.backend.user.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * Submits a product review after purchase.
 */
@RestController
@RequestMapping("/api/user/reviews")
public class UserReviewController {

    private final ReviewService reviewService;
    private final UserRepository userRepository;

    public UserReviewController(ReviewService reviewService, UserRepository userRepository) {
        this.reviewService = reviewService;
        this.userRepository = userRepository;
    }

    @PostMapping
    public ReviewResponse create(@Valid @RequestBody ReviewCreateRequest request, Authentication authentication) {
        User u = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        return reviewService.create(u.getId(), request);
    }
}
