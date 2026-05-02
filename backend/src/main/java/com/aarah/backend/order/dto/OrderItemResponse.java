package com.aarah.backend.order.dto;

import java.math.BigDecimal;

/**
 * DTO representing a single item within an order response.
 *
 * <p>
 * This DTO contains product details at the time of purchase.
 * </p>
 */
public class OrderItemResponse {

    /**
     * Product id snapshot.
     */
    private Long productId;

    /**
     * Product name snapshot.
     */
    private String productName;

    /**
     * Selected size.
     */
    private String size;

    /**
     * Selected color (variant).
     */
    private String color;

    /**
     * Quantity ordered.
     */
    private Integer quantity;

    /**
     * Price per unit.
     */
    private BigDecimal price;

    /**
     * Subtotal (price * quantity).
     */
    private BigDecimal subtotal;

    /**
     * Product slug snapshot.
     */
    private String productSlug;

    /**
     * Product image URL snapshot.
     */
    private String imageUrl;

    public OrderItemResponse() {
    }

    public String getProductSlug() {
        return productSlug;
    }

    public void setProductSlug(String productSlug) {
        this.productSlug = productSlug;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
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