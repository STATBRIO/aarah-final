package com.aarah.backend.product.controller;

import com.aarah.backend.product.dto.VariantImageRequest;
import com.aarah.backend.product.dto.VariantImageResponse;
import com.aarah.backend.product.service.VariantImageService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Admin APIs for variant-specific images.
 */
@RestController
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
@RequestMapping("/api/admin/variants/{variantId}/images")
public class AdminVariantImageController {

    private final VariantImageService variantImageService;

    public AdminVariantImageController(VariantImageService variantImageService) {
        this.variantImageService = variantImageService;
    }

    @PostMapping
    public VariantImageResponse add(@PathVariable Long variantId,
                                    @Valid @RequestBody VariantImageRequest request) {
        return variantImageService.addVariantImage(variantId, request);
    }

    @GetMapping
    public List<VariantImageResponse> list(@PathVariable Long variantId) {
        return variantImageService.getVariantImages(variantId);
    }
}
