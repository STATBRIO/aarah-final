package com.aarah.backend.review.service.impl;

import com.aarah.backend.exception.BadRequestException;
import com.aarah.backend.exception.ConflictException;
import com.aarah.backend.exception.ResourceNotFoundException;
import com.aarah.backend.order.repository.OrderItemRepository;
import com.aarah.backend.product.entity.Product;
import com.aarah.backend.product.repository.ProductRepository;
import com.aarah.backend.review.dto.ReviewCreateRequest;
import com.aarah.backend.review.dto.ReviewResponse;
import com.aarah.backend.review.entity.Review;
import com.aarah.backend.review.enums.ReviewStatus;
import com.aarah.backend.review.repository.ReviewRepository;
import com.aarah.backend.review.service.ReviewService;
import com.aarah.backend.user.entity.User;
import com.aarah.backend.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Enforces purchase-before-review and admin moderation transitions.
 */
@Service
public class ReviewServiceImpl implements ReviewService {

    private final ReviewRepository reviewRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final OrderItemRepository orderItemRepository;

    public ReviewServiceImpl(ReviewRepository reviewRepository,
                             UserRepository userRepository,
                             ProductRepository productRepository,
                             OrderItemRepository orderItemRepository) {
        this.reviewRepository = reviewRepository;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.orderItemRepository = orderItemRepository;
    }

    @Override
    public List<ReviewResponse> listForAdmin(ReviewStatus status) {
        if (status == null) {
            throw new BadRequestException("status is required");
        }
        return reviewRepository.findByStatusOrderByCreatedAtDesc(status).stream()
                .map(this::toAdminResponse)
                .toList();
    }

    @Override
    @Transactional
    public ReviewResponse approve(Long id, Long moderatorUserId) {
        if (moderatorUserId == null) {
            throw new BadRequestException("Moderator is required");
        }
        Review r = reviewRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found"));
        return switch (r.getStatus()) {
            case PENDING -> {
                r.setStatus(ReviewStatus.APPROVED);
                r.setModeratedAt(LocalDateTime.now());
                r.setModeratedBy(userRepository.getReferenceById(moderatorUserId));
                yield toResponse(reviewRepository.save(r));
            }
            case APPROVED -> throw new ConflictException("Review is already approved");
            case REJECTED -> throw new BadRequestException("Cannot approve a rejected review");
        };
    }

    @Override
    @Transactional
    public ReviewResponse reject(Long id, Long moderatorUserId) {
        if (moderatorUserId == null) {
            throw new BadRequestException("Moderator is required");
        }
        Review r = reviewRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found"));
        return switch (r.getStatus()) {
            case PENDING -> {
                r.setStatus(ReviewStatus.REJECTED);
                r.setModeratedAt(LocalDateTime.now());
                r.setModeratedBy(userRepository.getReferenceById(moderatorUserId));
                yield toResponse(reviewRepository.save(r));
            }
            case REJECTED -> throw new ConflictException("Review is already rejected");
            case APPROVED -> throw new BadRequestException("Cannot reject an approved review");
        };
    }

    @Override
    @Transactional
    public ReviewResponse create(Long userId, ReviewCreateRequest request) {
        if (reviewRepository.existsByUser_IdAndProduct_Id(userId, request.getProductId())) {
            throw new BadRequestException("Review already exists for this product");
        }
        if (!orderItemRepository.userHasPurchasedProduct(userId, request.getProductId())) {
            throw new BadRequestException("You can only review purchased products");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));

        Review r = new Review();
        r.setUser(user);
        r.setProduct(product);
        r.setRating(request.getRating());
        r.setComment(request.getComment());
        r.setStatus(ReviewStatus.PENDING);
        return toResponse(reviewRepository.save(r));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<ReviewResponse> listApprovedByProductId(Long productId) {
        return reviewRepository.findApprovedByProductId(productId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private ReviewResponse toResponse(Review r) {
        ReviewResponse resp = new ReviewResponse(
                r.getId(),
                r.getUser().getId(),
                r.getProduct().getId(),
                r.getRating(),
                r.getComment(),
                r.getStatus(),
                r.getCreatedAt()
        );
        attachModeration(r, resp);
        return resp;
    }

    private void attachModeration(Review r, ReviewResponse resp) {
        resp.setModeratedAt(r.getModeratedAt());
        if (r.getModeratedBy() != null) {
            User m = r.getModeratedBy();
            resp.setModeratedByUserId(m.getId());
            String modName = (m.getFirstName() + " " + m.getLastName()).trim();
            resp.setModeratedByName(modName.isEmpty() ? null : modName);
        }
    }

    private ReviewResponse toAdminResponse(Review r) {
        ReviewResponse resp = toResponse(r);
        User u = r.getUser();
        Product p = r.getProduct();
        String name = (u.getFirstName() + " " + u.getLastName()).trim();
        resp.setReviewerName(name.isEmpty() ? null : name);
        resp.setReviewerEmail(u.getEmail());
        resp.setProductName(p.getName());
        resp.setProductSlug(p.getSlug());
        return resp;
    }
}
