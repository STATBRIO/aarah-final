package com.aarah.backend.storefront.controller;

import com.aarah.backend.discount.dto.DiscountResponse;
import com.aarah.backend.discount.dto.DiscountValidateRequest;
import com.aarah.backend.discount.dto.DiscountValidateResponse;
import com.aarah.backend.discount.service.DiscountService;
import com.aarah.backend.user.service.CustomerIdentityResolver;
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
    private final CustomerIdentityResolver customerIdentityResolver;

    public StorefrontDiscountController(DiscountService discountService,
                                        CustomerIdentityResolver customerIdentityResolver) {
        this.discountService = discountService;
        this.customerIdentityResolver = customerIdentityResolver;
    }

    @GetMapping
    public List<DiscountResponse> listActive() {
        return discountService.listActiveStorefront();
    }

    @PostMapping("/validate")
    public DiscountValidateResponse validate(@Valid @RequestBody DiscountValidateRequest request,
                                             Authentication authentication) {
        Long userId = customerIdentityResolver.resolveUserId(authentication).orElse(null);
        return discountService.validate(request, userId);
    }
}
