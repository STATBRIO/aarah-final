package com.aarah.backend.payment.payglocal.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class PayGlocalPaymentData {

    private String totalAmount;
    private String txnCurrency;
    private PayGlocalBillingData billingData;

    public String getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(String totalAmount) {
        this.totalAmount = totalAmount;
    }

    public String getTxnCurrency() {
        return txnCurrency;
    }

    public void setTxnCurrency(String txnCurrency) {
        this.txnCurrency = txnCurrency;
    }

    public PayGlocalBillingData getBillingData() {
        return billingData;
    }

    public void setBillingData(PayGlocalBillingData billingData) {
        this.billingData = billingData;
    }
}
