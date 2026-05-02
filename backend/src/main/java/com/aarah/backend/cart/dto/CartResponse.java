package com.aarah.backend.cart.dto;

import java.math.BigDecimal;
import java.util.List;

/**

 * DTO representing the entire cart.
 */
public class CartResponse {

    /**

     * List of cart items.
     */
    private List<CartItemResponse> items;

    /**

     * Total amount of cart.
     */
    private BigDecimal totalAmount;

    public CartResponse(List<CartItemResponse> items,
                        BigDecimal totalAmount) {
        this.items = items;
        this.totalAmount = totalAmount;
    }

    public List<CartItemResponse> getItems() {
        return items;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }
}
