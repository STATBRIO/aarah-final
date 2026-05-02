package com.aarah.backend.cart.repository;

import com.aarah.backend.cart.entity.Cart;
import com.aarah.backend.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**

 * Repository responsible for database operations
 * related to Cart entity.
 */
public interface CartRepository extends JpaRepository<Cart, Long> {

    /**

     * Finds the cart belonging to a specific user.
     *
     * @param user user entity
     * @return optional cart
     */
    Optional<Cart> findByUser(User user);
}
