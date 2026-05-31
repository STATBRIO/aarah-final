package com.aarah.backend.payment.payglocal.dto;

public class PayGlocalInitiatePayload {

    private String merchantTxnId;
    private PayGlocalPaymentData paymentData;
    private String merchantCallbackURL;

    public String getMerchantTxnId() {
        return merchantTxnId;
    }

    public void setMerchantTxnId(String merchantTxnId) {
        this.merchantTxnId = merchantTxnId;
    }

    public PayGlocalPaymentData getPaymentData() {
        return paymentData;
    }

    public void setPaymentData(PayGlocalPaymentData paymentData) {
        this.paymentData = paymentData;
    }

    public String getMerchantCallbackURL() {
        return merchantCallbackURL;
    }

    public void setMerchantCallbackURL(String merchantCallbackURL) {
        this.merchantCallbackURL = merchantCallbackURL;
    }
}
