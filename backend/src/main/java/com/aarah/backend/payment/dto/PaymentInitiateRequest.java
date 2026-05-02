package com.aarah.backend.payment.dto;

/**
 * DTO used to initiate a payment for an order.
 *
 * <p>
 * This request is triggered when the user clicks
 * "Proceed to Payment".
 * </p>
 */
public class PaymentInitiateRequest {

    /**
     * Order number for which payment is being made.
     */
    private String orderNumber;

    public PaymentInitiateRequest() {
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public void setOrderNumber(String orderNumber) {
        this.orderNumber = orderNumber;
    }
}