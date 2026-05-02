package com.aarah.backend.order.dto;

/**
 * DTO used to create a new order.
 *
 * <p>
 * This request contains only the selected address ID.
 * Cart items are automatically fetched from the user's cart.
 * </p>
 *
 * API:
 * POST /api/orders
 */
public class OrderRequest {

    /**
     * ID of the selected address for delivery.
     */
    private Long addressId;

    /**
     * Optional coupon code — evaluated against the current cart before the order is placed.
     */
    private String discountCode;

    /**
     * Default constructor.
     */
    public OrderRequest() {
    }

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
}