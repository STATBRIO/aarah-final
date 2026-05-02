package com.aarah.backend.cart.service;

import com.aarah.backend.cart.dto.CartItemRequest;
import com.aarah.backend.cart.dto.CartResponse;
import com.aarah.backend.cart.dto.StorefrontCartRequest;

/**

 * Service responsible for handling
 * shopping cart operations.
 *
 * <p>
 * Each authenticated user has exactly one cart.
 */
public interface CartService {

    /**

     * Adds a product to the user's cart.
     *
     * If the product already exists in the cart,
     * the quantity will be increased.
     *
     * @param request cart item request
     * @return updated cart response
     */
    CartResponse addItemToCart(CartItemRequest request);

    /**

     * Retrieves the current user's cart.
     *
     * @return cart response
     */
    CartResponse getMyCart();

    /**

     * Updates the quantity of a cart item.
     *
     * @param cartItemId cart item ID
     * @param quantity updated quantity
     * @return updated cart
     */
    CartResponse updateCartItem(Long cartItemId, Integer quantity);

    /**

     * Removes an item from the cart.
     *
     * @param cartItemId cart item ID
     */
    void removeCartItem(Long cartItemId);

    /**
     * Replaces the cart with the given lines (one cart per user).
     *
     * @param body    payload from storefront
     * @param userId  authenticated user id from JWT
     * @return computed cart
     */
    CartResponse syncStorefrontCart(StorefrontCartRequest body, Long userId);
}
