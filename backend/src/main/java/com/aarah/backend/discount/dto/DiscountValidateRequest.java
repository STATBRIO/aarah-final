package com.aarah.backend.discount.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Validates a coupon against cart totals (and optionally line items for scoped / quantity rules).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class DiscountValidateRequest {

    @NotBlank
    private String code;

    /**
     * Whole-cart merchandise subtotal — required when {@link #cartLines} is absent.
     */
    private BigDecimal cartSubtotal;

    /**
     * When provided, subtotal is derived from line totals (recommended for accurate discounts).
     */
    private List<DiscountCartLineDto> cartLines = new ArrayList<>();

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public BigDecimal getCartSubtotal() {
        return cartSubtotal;
    }

    public void setCartSubtotal(BigDecimal cartSubtotal) {
        this.cartSubtotal = cartSubtotal;
    }

    public List<DiscountCartLineDto> getCartLines() {
        return cartLines;
    }

    public void setCartLines(List<DiscountCartLineDto> cartLines) {
        this.cartLines = cartLines != null ? cartLines : new ArrayList<>();
    }
}
