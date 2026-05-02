package com.aarah.backend.storefront.controller;

import com.aarah.backend.cart.dto.CartResponse;
import com.aarah.backend.cart.dto.StorefrontCartRequest;
import com.aarah.backend.cart.service.CartService;
import com.aarah.backend.user.entity.User;
import com.aarah.backend.user.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * Persists the customer cart from the storefront.
 */
@RestController
@RequestMapping("/api/storefront/cart")
public class StorefrontCartController {

    private final CartService cartService;
    private final UserRepository userRepository;

    public StorefrontCartController(CartService cartService, UserRepository userRepository) {
        this.cartService = cartService;
        this.userRepository = userRepository;
    }

    /**
     * Replaces the cart for {@code customerId} (must match JWT user).
     */
    @PostMapping
    public CartResponse sync(@Valid @RequestBody StorefrontCartRequest body, Authentication authentication) {
        User u = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        return cartService.syncStorefrontCart(body, u.getId());
    }
}
