package com.aarah.backend.discount.engine;

import java.math.BigDecimal;

/**
 * Normalized cart line used by {@link DiscountEngine}.
 */
public record DiscountCartLine(Long productId, Long categoryId, int quantity, BigDecimal lineSubtotal) {

    public DiscountCartLine {
        if (lineSubtotal == null || lineSubtotal.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("lineSubtotal must be non-negative");
        }
        if (quantity < 0) {
            throw new IllegalArgumentException("quantity must be non-negative");
        }
    }
}
