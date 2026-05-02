package com.aarah.backend.discount.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * One cart line for discount evaluation (storefront sends alongside coupon validation).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class DiscountCartLineDto {

    @NotNull
    private Long productId;

    @JsonProperty("categoryId")
    @JsonAlias("category_id")
    private Long categoryId;

    @NotNull
    private Integer quantity;

    @NotNull
    @JsonProperty("lineSubtotal")
    @JsonAlias("line_subtotal")
    private BigDecimal lineSubtotal;

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getLineSubtotal() {
        return lineSubtotal;
    }

    public void setLineSubtotal(BigDecimal lineSubtotal) {
        this.lineSubtotal = lineSubtotal;
    }
}
