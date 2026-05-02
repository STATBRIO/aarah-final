package com.aarah.backend.payment.dto;

/**
 * Body for {@code POST /api/payment/create-order} (mock checkout start).
 */
public class PaymentCreateOrderRequest {

    private String orderNumber;

    public String getOrderNumber() {
        return orderNumber;
    }

    public void setOrderNumber(String orderNumber) {
        this.orderNumber = orderNumber;
    }
}
