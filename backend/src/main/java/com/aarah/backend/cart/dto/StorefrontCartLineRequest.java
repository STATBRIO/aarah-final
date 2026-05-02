package com.aarah.backend.cart.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * One cart line: product variant (product size row) and quantity.
 */
public class StorefrontCartLineRequest {

    /**
     * {@link com.aarah.backend.product.entity.ProductSize} id.
     */
    @NotNull
    private Long variantId;

    @NotNull
    @Min(1)
    private Integer quantity;

    public Long getVariantId() {
        return variantId;
    }

    public void setVariantId(Long variantId) {
        this.variantId = variantId;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }
}
