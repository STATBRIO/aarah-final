package com.aarah.backend.storefront.controller;

import com.aarah.backend.discount.dto.DiscountResponse;
import com.aarah.backend.discount.dto.DiscountValidateRequest;
import com.aarah.backend.discount.dto.DiscountValidateResponse;
import com.aarah.backend.discount.service.DiscountService;
import com.aarah.backend.user.entity.User;
import com.aarah.backend.user.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Public coupon listing and validation.
 */
@RestController
@RequestMapping("/api/storefront/discounts")
public class StorefrontDiscountController {

    private final DiscountService discountService;
    private final UserRepository userRepository;

    public StorefrontDiscountController(DiscountService discountService, UserRepository userRepository) {
        this.discountService = discountService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public List<DiscountResponse> listActive() {
        return discountService.listActiveStorefront();
    }

    @PostMapping("/validate")
    public DiscountValidateResponse validate(@Valid @RequestBody DiscountValidateRequest request,
                                             Authentication authentication) {
        Long userId = null;
        if (authentication != null && authentication.isAuthenticated()) {
            userId = userRepository.findByEmail(authentication.getName()).map(User::getId).orElse(null);
        }
        return discountService.validate(request, userId);
    }
}
