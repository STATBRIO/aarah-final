package com.aarah.backend.payment.dto;

/**
 * DTO representing payment response sent to frontend.
 */
public class PaymentResponse {

    private String orderNumber;
    private String paymentStatus;
    private String paymentUrl;

    public PaymentResponse() {
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public void setOrderNumber(String orderNumber) {
        this.orderNumber = orderNumber;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public String getPaymentUrl() {
        return paymentUrl;
    }

    public void setPaymentUrl(String paymentUrl) {
        this.paymentUrl = paymentUrl;
    }
}