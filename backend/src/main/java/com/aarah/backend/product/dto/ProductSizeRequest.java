package com.aarah.backend.product.dto;

import com.aarah.backend.product.enums.Size;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

/**
 * DTO used when creating or updating a product variant (size/color/stock/price).
 */
public class ProductSizeRequest {

    @NotNull(message = "Size is required")
    private Size size;

    private String color;

    @NotNull(message = "Variant price is required")
    @Positive(message = "Variant price must be greater than zero")
    private BigDecimal variantPrice;

    @NotNull(message = "Stock is required")
    @Min(value = 0, message = "Stock cannot be negative")
    private Integer stock;

    public Size getSize() {
        return size;
    }

    public Integer getStock() {
        return stock;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public BigDecimal getVariantPrice() {
        return variantPrice;
    }

    public void setVariantPrice(BigDecimal variantPrice) {
        this.variantPrice = variantPrice;
    }

    public void setSize(Size size) {
        this.size = size;
    }

    public void setStock(Integer stock) {
        this.stock = stock;
    }
}
