package com.aarah.backend.payment.payglocal.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public class PayGlocalStatusResponse {

    private String gid;
    private String status;
    private String message;
    private String timestamp;
    private String reasonCode;
    private PayGlocalStatusData data;

    public String getGid() {
        return gid;
    }

    public void setGid(String gid) {
        this.gid = gid;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    public String getReasonCode() {
        return reasonCode;
    }

    public void setReasonCode(String reasonCode) {
        this.reasonCode = reasonCode;
    }

    public PayGlocalStatusData getData() {
        return data;
    }

    public void setData(PayGlocalStatusData data) {
        this.data = data;
    }

    /** Terminal payment status from nested data block (preferred) or top-level status. */
    public String effectiveGatewayStatus() {
        if (data != null && data.getStatus() != null && !data.getStatus().isBlank()) {
            return data.getStatus();
        }
        return status;
    }

    /** Reason code from nested data block (preferred) or top-level. */
    public String effectiveReasonCode() {
        if (data != null && data.getReasonCode() != null && !data.getReasonCode().isBlank()) {
            return data.getReasonCode();
        }
        return reasonCode;
    }

    public String effectiveMerchantTxnId() {
        if (data != null && data.getMerchantTxnId() != null && !data.getMerchantTxnId().isBlank()) {
            return data.getMerchantTxnId();
        }
        return null;
    }

    public String effectiveGid() {
        if (data != null && data.getGid() != null && !data.getGid().isBlank()) {
            return data.getGid();
        }
        return gid;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PayGlocalStatusData {
        private String status;
        private String detailedMessage;
        private String gid;

        @JsonProperty("merchantTxnId")
        private String merchantTxnId;

        @JsonProperty("Amount")
        private String amount;

        @JsonProperty("Currency")
        private String currency;

        private String reasonCode;

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public String getDetailedMessage() {
            return detailedMessage;
        }

        public void setDetailedMessage(String detailedMessage) {
            this.detailedMessage = detailedMessage;
        }

        public String getGid() {
            return gid;
        }

        public void setGid(String gid) {
            this.gid = gid;
        }

        public String getMerchantTxnId() {
            return merchantTxnId;
        }

        public void setMerchantTxnId(String merchantTxnId) {
            this.merchantTxnId = merchantTxnId;
        }

        public String getAmount() {
            return amount;
        }

        public void setAmount(String amount) {
            this.amount = amount;
        }

        public String getCurrency() {
            return currency;
        }

        public void setCurrency(String currency) {
            this.currency = currency;
        }

        public String getReasonCode() {
            return reasonCode;
        }

        public void setReasonCode(String reasonCode) {
            this.reasonCode = reasonCode;
        }
    }
}
