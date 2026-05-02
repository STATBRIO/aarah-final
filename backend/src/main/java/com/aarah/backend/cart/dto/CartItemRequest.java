package com.aarah.backend.cart.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**

 * DTO used when a user adds a product
 * to the cart.
 */
public class CartItemRequest {

    /**

     * ID of the selected product size.
     */
    @NotNull(message = "Product size ID is required")
    private Long productSizeId;

    /**

     * Quantity selected by the user.
     */
    @NotNull(message = "Quantity is required")
    @Min(value = 1, message = "Quantity must be at least 1")
    private Integer quantity;

    public Long getProductSizeId() {
        return productSizeId;
    }

    public void setProductSizeId(Long productSizeId) {
        this.productSizeId = productSizeId;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }
}
