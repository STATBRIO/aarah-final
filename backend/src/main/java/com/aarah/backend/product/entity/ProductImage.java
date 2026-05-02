package com.aarah.backend.product.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Entity representing images associated with a product.
 *
 * <p>
 * A product can have multiple images displayed in a gallery.
 * One of the images can be marked as the primary image
 * which is used as the product thumbnail.
 *
 * <p>
 * Images themselves are not stored in the database. Instead,
 * only the image URL/path is stored. The actual image files
 * are stored in file storage (local filesystem, CDN, or cloud storage).
 */
@Entity
@Table(name = "product_images")
public class ProductImage {

    /**
     * Unique identifier for the product image.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Product associated with this image.
     *
     * Many images can belong to one product.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    /**
     * URL or file path of the image.
     */
    @Column(nullable = false)
    private String imageUrl;

    /**
     * Indicates whether this image is the primary
     * thumbnail image for the product.
     */
    private Boolean isPrimary = false;

    /**
     * Determines the display order of images
     * in the product gallery.
     */
    private Integer displayOrder;

    /**
     * Timestamp indicating when the image was created.
     */
    private LocalDateTime createdAt = LocalDateTime.now();

    // -------- GETTERS AND SETTERS --------

    public Long getId() {
        return id;
    }

    public Product getProduct() {
        return product;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public Boolean getIsPrimary() {
        return isPrimary;
    }

    public Integer getDisplayOrder() {
        return displayOrder;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public void setIsPrimary(Boolean primary) {
        isPrimary = primary;
    }

    public void setDisplayOrder(Integer displayOrder) {
        this.displayOrder = displayOrder;
    }
}