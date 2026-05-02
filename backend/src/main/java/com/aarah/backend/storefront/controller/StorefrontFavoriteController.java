package com.aarah.backend.storefront.controller;

import com.aarah.backend.common.api.ApiResponse;
import com.aarah.backend.favorite.dto.FavoriteRequest;
import com.aarah.backend.favorite.dto.FavoriteResponse;
import com.aarah.backend.favorite.dto.WishlistItemResponse;
import com.aarah.backend.favorite.service.FavoriteService;
import com.aarah.backend.user.entity.User;
import com.aarah.backend.user.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * Wishlist persistence.
 */
@RestController
@RequestMapping({"/api/storefront/favorites", "/api/storefront/wishlist"})
public class StorefrontFavoriteController {

    private final FavoriteService favoriteService;
    private final UserRepository userRepository;

    public StorefrontFavoriteController(FavoriteService favoriteService, UserRepository userRepository) {
        this.favoriteService = favoriteService;
        this.userRepository = userRepository;
    }

    @PostMapping
    public FavoriteResponse add(@Valid @RequestBody FavoriteRequest request, Authentication authentication) {
        User u = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        return favoriteService.add(u.getId(), request);
    }

    @DeleteMapping("/{productId}")
    public ApiResponse<Void> remove(@PathVariable Long productId, Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        favoriteService.remove(user.getId(), productId);
        return ApiResponse.success("Removed from favorites", null);
    }

    /**
     * Returns the current user's wishlist.
     */
    @GetMapping({"", "/wishlist"})
    public java.util.List<com.aarah.backend.product.dto.ProductResponse> wishlist(Authentication authentication) {
        User u = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        return favoriteService.listByUser(u.getId());
    }
}
