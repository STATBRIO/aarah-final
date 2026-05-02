package com.aarah.backend.product.controller;

import com.aarah.backend.product.dto.ProductSizeRequest;
import com.aarah.backend.product.dto.ProductSizeResponse;
import com.aarah.backend.product.service.ProductSizeService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Admin APIs for product variants (size/color/stock).
 */
@RestController
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
@RequestMapping("/api/admin/products/{productId}/variants")
public class AdminProductVariantController {

    private final ProductSizeService productSizeService;

    public AdminProductVariantController(ProductSizeService productSizeService) {
        this.productSizeService = productSizeService;
    }

    @GetMapping
    public List<ProductSizeResponse> list(@PathVariable Long productId) {
        return productSizeService.getProductSizesForAdmin(productId);
    }

    @PostMapping
    public ProductSizeResponse add(@PathVariable Long productId, @Valid @RequestBody ProductSizeRequest request) {
        return productSizeService.addProductSize(productId, request);
    }

    @PutMapping("/{variantId}")
    public ProductSizeResponse update(@PathVariable Long variantId, @Valid @RequestBody ProductSizeRequest request) {
        return productSizeService.updateProductSize(variantId, request);
    }

    @DeleteMapping("/{variantId}")
    public void delete(@PathVariable Long variantId) {
        productSizeService.deleteProductSize(variantId);
    }
}
