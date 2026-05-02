package com.aarah.backend.cart.repository;

import com.aarah.backend.cart.entity.Cart;
import com.aarah.backend.cart.entity.CartItem;
import com.aarah.backend.product.entity.ProductSize;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**

 * Repository responsible for database operations
 * related to CartItem entity.
 */
public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    /**

     * Retrieves all items inside a cart.
     *
     * @param cart cart entity
     * @return list of cart items
     */
    List<CartItem> findByCart(Cart cart);

    /**

     * Finds a cart item by cart and product size.
     * Used to prevent duplicate items in cart.
     *
     * @param cart cart entity
     * @param productSize product size
     * @return optional cart item
     */
    Optional<CartItem> findByCartAndProductSize(Cart cart, ProductSize productSize);

    /**
     * Finds cart item row by cart id and variant id.
     */
    Optional<CartItem> findByCartIdAndProductSizeId(Long cartId, Long productSizeId);

    /**
     * Deletes all cart items belonging to a specific cart.
     *
     * @param cart cart entity
     */
    void deleteByCart(Cart cart);

    /**
     * Checks if any cart item references the given product size.
     *
     * @param productSizeId variant id
     * @return true when referenced
     */
    boolean existsByProductSizeId(Long productSizeId);
}
