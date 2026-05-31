package com.aarah.backend.payment.dto;

/**
 * DTO representing payment response sent to frontend.
 */
public class PaymentResponse {

    private String orderNumber;
    private String checkoutSessionId;
    private String paymentStatus;
    private String paymentUrl;
    private String gid;
    /** Resolved PayGlocal browser return URL host (diagnostics, non-secret). */
    private String setupReturnUrlHost;
    private Boolean setupLocalhostReturnUrl;
    private Boolean setupApiKeyConfigured;
    private String setupAuthMode;
    private String setupMessage;

    public PaymentResponse() {
    }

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

    public String getGid() {
        return gid;
    }

    public void setGid(String gid) {
        this.gid = gid;
    }

    public String getSetupReturnUrlHost() {
        return setupReturnUrlHost;
    }

    public void setSetupReturnUrlHost(String setupReturnUrlHost) {
        this.setupReturnUrlHost = setupReturnUrlHost;
    }

    public Boolean getSetupLocalhostReturnUrl() {
        return setupLocalhostReturnUrl;
    }

    public void setSetupLocalhostReturnUrl(Boolean setupLocalhostReturnUrl) {
        this.setupLocalhostReturnUrl = setupLocalhostReturnUrl;
    }

    public Boolean getSetupApiKeyConfigured() {
        return setupApiKeyConfigured;
    }

    public void setSetupApiKeyConfigured(Boolean setupApiKeyConfigured) {
        this.setupApiKeyConfigured = setupApiKeyConfigured;
    }

    public String getSetupAuthMode() {
        return setupAuthMode;
    }

    public void setSetupAuthMode(String setupAuthMode) {
        this.setupAuthMode = setupAuthMode;
    }

    public String getSetupMessage() {
        return setupMessage;
    }

    public void setSetupMessage(String setupMessage) {
        this.setupMessage = setupMessage;
    }
}