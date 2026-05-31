package com.aarah.backend.checkout.dto;

/**
 * Create a pre-payment checkout session (no order row until payment succeeds).
 */
public class CheckoutSessionRequest {

    private Long addressId;
    private String discountCode;
    private String idempotencyKey;

    public Long getAddressId() {
        return addressId;
    }

    public void setAddressId(Long addressId) {
        this.addressId = addressId;
    }

    public String getDiscountCode() {
        return discountCode;
    }

    public void setDiscountCode(String discountCode) {
        this.discountCode = discountCode;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }
}
