package com.aarah.backend.payment.dto;

/**
 * DTO used to verify a payment after completion.
 *
 * <p>
 * This will be called either from frontend or webhook
 * depending on payment gateway integration.
 * </p>
 */
public class PaymentVerifyRequest {

    private String orderNumber;
    private String paymentId;
    private String signature;

    public PaymentVerifyRequest() {
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public void setOrderNumber(String orderNumber) {
        this.orderNumber = orderNumber;
    }

    public String getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(String paymentId) {
        this.paymentId = paymentId;
    }

    public String getSignature() {
        return signature;
    }

    public void setSignature(String signature) {
        this.signature = signature;
    }
}