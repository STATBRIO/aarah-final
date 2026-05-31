package com.aarah.backend.payment.dto;

/**
 * Body for {@code POST /api/payment/create-order} (mock checkout start).
 */
public class PaymentCreateOrderRequest {

    private String orderNumber;
    private String checkoutSessionId;

    public String getOrderNumber() {
        return orderNumber;
    }

    public void setOrderNumber(String orderNumber) {
        this.orderNumber = orderNumber;
    }

    public String getCheckoutSessionId() {
        return checkoutSessionId;
    }

    public void setCheckoutSessionId(String checkoutSessionId) {
        this.checkoutSessionId = checkoutSessionId;
    }
}
