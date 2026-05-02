package com.aarah.backend.product.entity;

import com.aarah.backend.product.enums.Size;
import jakarta.persistence.*;

import java.math.BigDecimal;

/**
 * Product variant: size, optional color, optional override price, and stock.
 *
 * <p>
 * Each product can have multiple sizes such as:
 * S, M, L, XL etc.
 *
 * This entity also stores stock quantity for each size.
 *
 * Example:
 * Product: Maternity Gown
 *
 * Size | Stock
 * ------------
 * S    | 10
 * M    | 8
 * L    | 5
 *
 * This design allows accurate inventory tracking and
 * prevents selling out-of-stock sizes.
 */
@Entity
@Table(name = "product_sizes")
public class ProductSize {

    /**
     * Unique identifier for product size record.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Product associated with this size.
     *
     * Many sizes belong to one product.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;


    /**
     * Size of the product.
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Size size;

    /**
     * Optional color for this variant (e.g. Navy).
     */
    @Column(name = "color")
    private String color;

    @Column(name = "color_hex")
    private String colorHex;

    @Column(name = "sku")
    private String sku;

    /**
     * Selling price for this variant (required for cart and checkout).
     */
    @Column(name = "variant_price")
    private BigDecimal variantPrice;

    /**
     * Available inventory quantity for this specific size.
     *
     * Example:
     * Product: Maternity Dress
     * Size: M
     * Stock: 10
     *
     * This value is used for inventory validation when
     * users add items to cart or place orders.
     */
    @Column(nullable = false)
    private Integer stock;

    /**
     * Indicates whether this size option is active.
     */
    private Boolean isActive = true;

    /**
     * Version field used for optimistic locking.
     * Prevents concurrent stock updates from causing overselling.
     */
    @Version
    private Long version;

    /* Getters and Setters */

    public Long getId() {
        return id;
    }

    public Product getProduct() {
        return product;
    }

    public Integer getStock() {
        return stock;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public void setStock(Integer stock) {
        this.stock = stock;
    }

    public void setIsActive(Boolean active) {
        isActive = active;
    }

    public Size getSize() {
        return size;
    }

    public void setSize(Size size) {
        this.size = size;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public String getColorHex() {
        return colorHex;
    }

    public void setColorHex(String colorHex) {
        this.colorHex = colorHex;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public BigDecimal getVariantPrice() {
        return variantPrice;
    }

    public void setVariantPrice(BigDecimal variantPrice) {
        this.variantPrice = variantPrice;
    }
}