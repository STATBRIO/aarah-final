package com.aarah.backend.order.entity;

import com.aarah.backend.product.entity.Product;
import com.aarah.backend.product.entity.ProductSize;

import jakarta.persistence.*;

import java.math.BigDecimal;

/**
 * Entity representing an item within an order.
 *
 * <p>
 * Each OrderItem corresponds to a single product purchased
 * as part of an Order.
 * </p>
 *
 * <p>
 * IMPORTANT:
 * This entity stores a snapshot of product details such as:
 * - product name
 * - price
 *
 * This ensures that changes in the Product table do not affect
 * historical order data.
 * </p>
 *
 * Table: order_items
 */
@Entity
@Table(name = "order_items")
public class OrderItem {

    /**
     * Primary key of the order item.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Associated order.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    /**
     * Reference to the product.
     */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    /**
     * Snapshot of product name at the time of order.
     */
    @Column(name = "product_name", nullable = false)
    private String productName;

    /**
     * Size selected by the user.
     * Example: S, M, L, XL
     */
    @Column(name = "size", nullable = false)
    private String size;

    /**
     * Color snapshot for the variant.
     */
    @Column(name = "color")
    private String color;

    /**
     * Variant used for stock adjustments (nullable for legacy rows).
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_size_id")
    private ProductSize productSize;

    /**
     * Quantity ordered.
     */
    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    /**
     * Price per unit at the time of purchase.
     */
    @Column(name = "price", nullable = false)
    private BigDecimal price;

    /**
     * Subtotal for this item (price * quantity).
     */
    @Column(name = "subtotal", nullable = false)
    private BigDecimal subtotal;

    /**
     * Default constructor required by JPA.
     */
    public OrderItem() {
    }

    /* ==================== Getters and Setters ==================== */

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Order getOrder() {
        return order;
    }

    public void setOrder(Order order) {
        this.order = order;
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getSize() {
        return size;
    }

    public void setSize(String size) {
        this.size = size;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public ProductSize getProductSize() {
        return productSize;
    }

    public void setProductSize(ProductSize productSize) {
        this.productSize = productSize;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }
}