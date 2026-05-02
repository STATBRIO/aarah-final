package com.aarah.backend.product.util;

import com.aarah.backend.exception.BadRequestException;
import com.aarah.backend.product.entity.ProductSize;

import java.math.BigDecimal;

/**
 * Resolves the customer-facing unit price for a product variant.
 */
public final class ProductPricing {

    private ProductPricing() {
    }

    /**
     * Selling unit price comes from the variant only.
     */
    public static BigDecimal unitPrice(ProductSize variant) {
        if (variant == null || variant.getVariantPrice() == null) {
            throw new BadRequestException("Product variant price is required");
        }
        return variant.getVariantPrice();
    }
}
