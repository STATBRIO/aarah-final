package com.aarah.backend.payment.payglocal.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class PayGlocalInitiateResponse {

    private String gid;
    private String status;
    private String message;
    private String timestamp;
    private String reasonCode;
    private PayGlocalInitiateData data;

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

    public PayGlocalInitiateData getData() {
        return data;
    }

    public void setData(PayGlocalInitiateData data) {
        this.data = data;
    }
}
