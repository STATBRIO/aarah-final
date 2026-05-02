package com.aarah.backend.discount.dto;

import java.math.BigDecimal;

/**
 * Result of coupon validation / preview.
 */
public class DiscountValidateResponse {

    private boolean valid;
    private String message;
    /** Merchandise discount only (zero when type is FREE_SHIPPING). */
    private BigDecimal discountAmount;
    /** True when coupon waives shipping — not included in {@link #discountAmount}. */
    private boolean freeShipping;
    /** Cart merchandise subtotal after {@link #discountAmount}; equals subtotal when only free shipping applies. */
    private BigDecimal finalSubtotal;
    private String desc;
    private String terms;

    public DiscountValidateResponse(boolean valid, String message, BigDecimal discountAmount) {
        this(valid, message, discountAmount, false, null, null, null);
    }

    public DiscountValidateResponse(boolean valid, String message, BigDecimal discountAmount,
                                    boolean freeShipping, BigDecimal finalSubtotal) {
        this(valid, message, discountAmount, freeShipping, finalSubtotal, null, null);
    }

    public DiscountValidateResponse(boolean valid, String message, BigDecimal discountAmount,
                                    boolean freeShipping, BigDecimal finalSubtotal,
                                    String desc, String terms) {
        this.valid = valid;
        this.message = message;
        this.discountAmount = discountAmount != null ? discountAmount : BigDecimal.ZERO;
        this.freeShipping = freeShipping;
        this.finalSubtotal = finalSubtotal;
        this.desc = desc;
        this.terms = terms;
    }

    public boolean isValid() {
        return valid;
    }

    public String getMessage() {
        return message;
    }

    public BigDecimal getDiscountAmount() {
        return discountAmount;
    }

    public boolean isFreeShipping() {
        return freeShipping;
    }

    public BigDecimal getFinalSubtotal() {
        return finalSubtotal;
    }

    public String getDesc() {
        return desc;
    }

    public String getTerms() {
        return terms;
    }
}
