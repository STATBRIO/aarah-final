package com.aarah.backend.cart.entity;

import com.aarah.backend.user.entity.User;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/**

 * Entity representing a shopping cart.
 *
 * <p>
 * Each user has exactly one cart in the system.
 * The cart stores items that the user intends to purchase.
 *
 * <p>
 * Cart items are stored separately in the CartItem entity.
 */
@Entity
@Table(name = "carts")
public class Cart {

    /**

     * Primary key of the cart.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**

     * The user who owns this cart.
     */
    @OneToOne
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    /**

     * Timestamp when the cart was created.
     */
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    /**

     * Timestamp when the cart was last updated.
     */
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /**

     * Default constructor required by JPA.
     */
    public Cart() {}

    /**

     * Constructor for creating a new cart.
     *
     * @param user the user who owns the cart
     */
    public Cart(User user) {
        this.user = user;
        this.createdAt = LocalDateTime.now();
    }

    /**

     * Returns the cart ID.
     */
    public Long getId() {
        return id;
    }

    /**

     * Returns the user.
     */
    public User getUser() {
        return user;
    }

    /**

     * Sets the user.
     */
    public void setUser(User user) {
        this.user = user;
    }

    /**

     * Returns created timestamp.
     */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /**

     * Sets created timestamp.
     */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    /**

     * Returns updated timestamp.
     */
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    /**

     * Sets updated timestamp.
     */
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
