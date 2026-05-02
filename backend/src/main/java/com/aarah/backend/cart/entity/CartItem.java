package com.aarah.backend.cart.entity;

import com.aarah.backend.product.entity.ProductSize;
import jakarta.persistence.*;

/**

 * Entity representing an item inside a user's cart.
 *
 * <p>
 * Each cart item corresponds to a specific product size
 * and quantity selected by the user.
 */
@Entity
@Table(name = "cart_items", uniqueConstraints = {@UniqueConstraint(columnNames = {"cart_id", "product_size_id"})})
public class CartItem {

    /**

     * Primary key of the cart item.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**

     * The cart that owns this item.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cart_id", nullable = false)
    private Cart cart;

    /**

     * Product size associated with this cart item.
     * Example: Product = Maternity Gown, Size = M
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_size_id", nullable = false)
    private ProductSize productSize;

    /**

     * Quantity selected by the user.
     */
    @Column(nullable = false)
    private Integer quantity;

    /**

     * Default constructor required by JPA.
     */
    public CartItem() {}

    /**

     * Constructor used when creating a new cart item.
     *
     * @param cart the cart
     * @param productSize product size
     * @param quantity quantity selected
     */
    public CartItem(Cart cart, ProductSize productSize, Integer quantity) {
        this.cart = cart;
        this.productSize = productSize;
        this.quantity = quantity;
    }

    /**

     * Returns the cart item ID.
     */
    public Long getId() {
        return id;
    }

    /**

     * Returns the cart.
     */
    public Cart getCart() {
        return cart;
    }

    /**

     * Sets the cart.
     */
    public void setCart(Cart cart) {
        this.cart = cart;
    }

    /**

     * Returns the product size.
     */
    public ProductSize getProductSize() {
        return productSize;
    }

    /**

     * Sets the product size.
     */
    public void setProductSize(ProductSize productSize) {
        this.productSize = productSize;
    }

    /**

     * Returns the quantity.
     */
    public Integer getQuantity() {
        return quantity;
    }

    /**

     * Sets the quantity.
     */
    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }
}
