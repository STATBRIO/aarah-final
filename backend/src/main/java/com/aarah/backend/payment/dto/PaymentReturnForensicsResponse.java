package com.aarah.backend.payment.dto;

/**
 * Result of return-page forensics + immediate Status API verification.
 */
public class PaymentReturnForensicsResponse {

    private boolean recorded;
    private String merchantTxnId;
    private String gid;
    private String initiateReasonCode;
    private String initiateGatewayStatus;
    private String returnStatus;
    private String returnReasonCode;
    private String statusVerifyOutcome;
    private String statusVerifyGatewayStatus;
    private boolean hostedSessionLikelyInvalidated;
    /** Machine-readable hint for return page (e.g. API_KEY_MISSING, LOCALHOST_RETURN_URL). */
    private String diagnosticCode;
    private String message;

    public boolean isRecorded() {
        return recorded;
    }

    public void setRecorded(boolean recorded) {
        this.recorded = recorded;
    }

    public String getMerchantTxnId() {
        return merchantTxnId;
    }

    public void setMerchantTxnId(String merchantTxnId) {
        this.merchantTxnId = merchantTxnId;
    }

    public String getGid() {
        return gid;
    }

    public void setGid(String gid) {
        this.gid = gid;
    }

    public String getInitiateReasonCode() {
        return initiateReasonCode;
    }

    public void setInitiateReasonCode(String initiateReasonCode) {
        this.initiateReasonCode = initiateReasonCode;
    }

    public String getInitiateGatewayStatus() {
        return initiateGatewayStatus;
    }

    public void setInitiateGatewayStatus(String initiateGatewayStatus) {
        this.initiateGatewayStatus = initiateGatewayStatus;
    }

    public String getReturnStatus() {
        return returnStatus;
    }

    public void setReturnStatus(String returnStatus) {
        this.returnStatus = returnStatus;
    }

    public String getReturnReasonCode() {
        return returnReasonCode;
    }

    public void setReturnReasonCode(String returnReasonCode) {
        this.returnReasonCode = returnReasonCode;
    }

    public String getStatusVerifyOutcome() {
        return statusVerifyOutcome;
    }

    public void setStatusVerifyOutcome(String statusVerifyOutcome) {
        this.statusVerifyOutcome = statusVerifyOutcome;
    }

    public String getStatusVerifyGatewayStatus() {
        return statusVerifyGatewayStatus;
    }

    public void setStatusVerifyGatewayStatus(String statusVerifyGatewayStatus) {
        this.statusVerifyGatewayStatus = statusVerifyGatewayStatus;
    }

    public boolean isHostedSessionLikelyInvalidated() {
        return hostedSessionLikelyInvalidated;
    }

    public void setHostedSessionLikelyInvalidated(boolean hostedSessionLikelyInvalidated) {
        this.hostedSessionLikelyInvalidated = hostedSessionLikelyInvalidated;
    }

    public String getDiagnosticCode() {
        return diagnosticCode;
    }

    public void setDiagnosticCode(String diagnosticCode) {
        this.diagnosticCode = diagnosticCode;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
