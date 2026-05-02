package com.aarah.backend.product.controller;

import com.aarah.backend.product.dto.ProductImageRequest;
import com.aarah.backend.product.dto.ProductImageResponse;
import com.aarah.backend.product.service.ProductImageService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Admin product gallery.
 */
@RestController
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
@RequestMapping("/api/admin/products/{productId}/images")
public class AdminProductImageController {

    private final ProductImageService productImageService;

    public AdminProductImageController(ProductImageService productImageService) {
        this.productImageService = productImageService;
    }

    @GetMapping
    public List<ProductImageResponse> list(@PathVariable Long productId) {
        return productImageService.getProductImages(productId);
    }

    @PostMapping
    public ProductImageResponse add(@PathVariable Long productId, @Valid @RequestBody ProductImageRequest request) {
        return productImageService.addProductImage(productId, request);
    }

    @DeleteMapping("/{imageId}")
    public void delete(@PathVariable Long imageId) {
        productImageService.deleteProductImage(imageId);
    }
}
