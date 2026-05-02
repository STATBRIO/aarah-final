package com.aarah.backend.storefront.controller;

import com.aarah.backend.product.dto.ProductResponse;
import com.aarah.backend.product.dto.StorefrontProductDetailResponse;
import com.aarah.backend.product.service.ProductService;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

/**
 * Public catalog APIs.
 */
@RestController
@RequestMapping("/api/storefront/products")
public class StorefrontProductController {

    private final ProductService productService;

    public StorefrontProductController(ProductService productService) {
        this.productService = productService;
    }

    /**
     * Filtered, paginated product list.
     */
    @GetMapping
    public Page<ProductResponse> list(@RequestParam(required = false) String category,
                                      @RequestParam(required = false) String search,
                                      @RequestParam(required = false) String sortBy,
                                      @RequestParam(required = false) String size,
                                      @RequestParam(required = false) String fabric,
                                      @RequestParam(required = false) Boolean bestSeller,
                                      @RequestParam(required = false) Boolean newArrival,
                                      @RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "20") int pageSize) {
        return productService.storefrontProducts(category, search, sortBy, size, fabric, bestSeller, newArrival, page, pageSize);
    }

    /**
     * PDP payload for an active product.
     */
    @GetMapping("/{slug}")
    public StorefrontProductDetailResponse bySlug(@PathVariable String slug) {
        return productService.getStorefrontProductBySlug(slug);
    }
}
