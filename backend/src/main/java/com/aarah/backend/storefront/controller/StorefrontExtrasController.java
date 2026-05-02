package com.aarah.backend.storefront.controller;

import com.aarah.backend.cart.dto.CartResponse;
import com.aarah.backend.cart.service.CartService;
import com.aarah.backend.favorite.dto.WishlistItemResponse;
import com.aarah.backend.favorite.service.FavoriteService;
import com.aarah.backend.product.repository.ProductRepository;
import com.aarah.backend.product.repository.ProductSizeRepository;
import com.aarah.backend.review.dto.ReviewResponse;
import com.aarah.backend.review.service.ReviewService;
import com.aarah.backend.user.entity.User;
import com.aarah.backend.user.repository.UserRepository;
import com.aarah.backend.exception.BadRequestException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.aarah.backend.product.dto.ProductResponse;

import java.util.List;

/**
 * Additional storefront APIs required by frontend.
 */
@RestController
@RequestMapping("/api/storefront")
public class StorefrontExtrasController {

    private final CartService cartService;
    private final FavoriteService favoriteService;
    private final ProductRepository productRepository;
    private final ProductSizeRepository productSizeRepository;
    private final ReviewService reviewService;
    private final UserRepository userRepository;

    /**
     * @param cartService cart service
     * @param favoriteService wishlist service
     * @param productRepository product repository
     * @param productSizeRepository variant repository
     * @param reviewService review service
     * @param userRepository user repository
     */
    public StorefrontExtrasController(CartService cartService,
                                      FavoriteService favoriteService,
                                      ProductRepository productRepository,
                                      ProductSizeRepository productSizeRepository,
                                      ReviewService reviewService,
                                      UserRepository userRepository) {
        this.cartService = cartService;
        this.favoriteService = favoriteService;
        this.productRepository = productRepository;
        this.productSizeRepository = productSizeRepository;
        this.reviewService = reviewService;
        this.userRepository = userRepository;
    }

    /**
     * Returns current authenticated user's cart.
     *
     * @return cart response
     */
    @GetMapping("/cart")
    public CartResponse cart() {
        return cartService.getMyCart();
    }


    /**
     * Returns current authenticated user's wishlist.
     *
     * @param authentication current authentication
     * @return wishlist rows
     */
    @GetMapping("/wishlist")
    public List<ProductResponse> wishlist(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            throw new BadRequestException("Authentication not available");
        }
        User u = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        return favoriteService.listByUser(u.getId());
    }

    /**
     * Returns distinct fabrics from active products.
     *
     * @return fabric list
     */
    @GetMapping("/fabrics")
    public List<String> fabrics() {
        return productRepository.findDistinctActiveFabrics();
    }

    /**
     * Returns available size labels from active variants.
     *
     * @return size list
     */
    @GetMapping("/sizes")
    public List<String> sizes() {
        return productSizeRepository.findDistinctAvailableSizes().stream()
                .map(Enum::name)
                .toList();
    }

    /**
     * Returns approved reviews for a product.
     *
     * @param productId product id
     * @return reviews
     */
    @GetMapping("/reviews")
    public List<ReviewResponse> reviews(@RequestParam Long productId) {
        return reviewService.listApprovedByProductId(productId);
    }
}
