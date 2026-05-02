package com.aarah.backend.product.dto;

import com.aarah.backend.product.enums.Size;

import java.math.BigDecimal;
import java.util.List;

/**
 * Variant (size/color/stock) returned to clients.
 */
public class ProductSizeResponse {

    private Long id;
    private Long productId;
    private Size size;
    private String color;
    private String colorHex;
    private String sku;
    private BigDecimal variantPrice;
    private Integer stock;
    private Boolean isActive;
    private List<VariantImageResponse> images;

    /**
     * @param id           variant pk
     * @param productId    owning product
     * @param size         size enum
     * @param color        optional color
     * @param variantPrice unit selling price for this variant
     * @param stock        available qty
     * @param isActive     listing flag
     */
    public ProductSizeResponse(Long id,
                               Long productId,
                               Size size,
                               String color,
                               BigDecimal variantPrice,
                               Integer stock,
                               Boolean isActive) {
        this(id, productId, size, color, null, null, variantPrice, stock, isActive, List.of());
    }

    public ProductSizeResponse(Long id,
                               Long productId,
                               Size size,
                               String color,
                               String colorHex,
                               String sku,
                               BigDecimal variantPrice,
                               Integer stock,
                               Boolean isActive,
                               List<VariantImageResponse> images) {
        this.id = id;
        this.productId = productId;
        this.size = size;
        this.color = color;
        this.colorHex = colorHex;
        this.sku = sku;
        this.variantPrice = variantPrice;
        this.stock = stock;
        this.isActive = isActive;
        this.images = images == null ? List.of() : images;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public Long getId() {
        return id;
    }

    public Size getSize() {
        return size;
    }

    public String getColor() {
        return color;
    }

    public String getColorHex() {
        return colorHex;
    }

    public String getSku() {
        return sku;
    }

    public BigDecimal getVariantPrice() {
        return variantPrice;
    }

    public Integer getStock() {
        return stock;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public List<VariantImageResponse> getImages() {
        return images;
    }

    public void setImages(List<VariantImageResponse> images) {
        this.images = images == null ? List.of() : images;
    }
}
