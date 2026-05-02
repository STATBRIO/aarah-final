package com.aarah.backend.discount.engine;

import com.aarah.backend.discount.dto.DiscountValidateResponse;

import java.math.BigDecimal;

/**
 * Result of evaluating a coupon against a cart — usable from validate API and checkout.
 */
public class DiscountApplicationResult {

    private final boolean valid;
    private final String message;
    private final Long discountId;
    /** Merchandise subtotal discount only (never includes shipping waiver). */
    private final BigDecimal discountAmount;
    private final boolean freeShipping;
    private final BigDecimal cartSubtotalBefore;
    private final BigDecimal cartSubtotalAfter;
    private final String desc;
    private final String terms;

    public DiscountApplicationResult(boolean valid, String message, Long discountId,
                                     BigDecimal discountAmount, boolean freeShipping,
                                     BigDecimal cartSubtotalBefore, BigDecimal cartSubtotalAfter,
                                     String desc, String terms) {
        this.valid = valid;
        this.message = message;
        this.discountId = discountId;
        this.discountAmount = discountAmount != null ? discountAmount : BigDecimal.ZERO;
        this.freeShipping = freeShipping;
        this.cartSubtotalBefore = cartSubtotalBefore != null ? cartSubtotalBefore : BigDecimal.ZERO;
        this.cartSubtotalAfter = cartSubtotalAfter != null ? cartSubtotalAfter : BigDecimal.ZERO;
        this.desc = desc;
        this.terms = terms;
    }

    public static DiscountApplicationResult invalid(String message, BigDecimal cartSubtotalBefore) {
        BigDecimal sub = cartSubtotalBefore != null ? cartSubtotalBefore : BigDecimal.ZERO;
        return new DiscountApplicationResult(false, message, null, BigDecimal.ZERO, false, sub, sub, null, null);
    }

    public DiscountValidateResponse toValidateResponse() {
        return new DiscountValidateResponse(valid, message, discountAmount, freeShipping, cartSubtotalAfter, desc, terms);
    }

    public boolean isValid() {
        return valid;
    }

    public String getMessage() {
        return message;
    }

    public Long getDiscountId() {
        return discountId;
    }

    public BigDecimal getDiscountAmount() {
        return discountAmount;
    }

    public boolean isFreeShipping() {
        return freeShipping;
    }

    public BigDecimal getCartSubtotalBefore() {
        return cartSubtotalBefore;
    }

    public BigDecimal getCartSubtotalAfter() {
        return cartSubtotalAfter;
    }
}
