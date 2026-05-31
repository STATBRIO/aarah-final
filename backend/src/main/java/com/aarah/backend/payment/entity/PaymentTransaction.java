package com.aarah.backend.payment.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payment_transactions", indexes = {
        @Index(name = "idx_payment_txn_order", columnList = "order_id"),
        @Index(name = "idx_payment_txn_gid", columnList = "gateway_transaction_id", unique = true),
        @Index(name = "idx_payment_txn_merchant_txn", columnList = "merchant_txn_id"),
        @Index(name = "idx_payment_txn_status_updated", columnList = "status, updated_at")
})
public class PaymentTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id")
    private Long orderId;

    @Column(name = "checkout_session_id", length = 36)
    private String checkoutSessionId;

    @Column(name = "merchant_txn_id", nullable = false)
    private String merchantTxnId;

    @Column(name = "merchant_unique_id", nullable = false, unique = true)
    private String merchantUniqueId;

    @Column(name = "gateway_transaction_id", unique = true)
    private String gatewayTransactionId;

    @Column(name = "gateway", nullable = false)
    private String gateway;

    @Column(name = "amount", nullable = false)
    private BigDecimal amount;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "raw_initiate_response", columnDefinition = "text")
    private String rawInitiateResponse;

    @Column(name = "gateway_status", length = 64)
    private String gatewayStatus;

    @Column(name = "reason_code", length = 64)
    private String reasonCode;

    @Column(name = "detailed_message", columnDefinition = "text")
    private String detailedMessage;

    @Column(name = "raw_callback_payload", columnDefinition = "text")
    private String rawCallbackPayload;

    @Column(name = "raw_status_response", columnDefinition = "text")
    private String rawStatusResponse;

    /** Temporary diagnostics from browser /payment/return query capture. */
    @Column(name = "return_forensics_json", columnDefinition = "text")
    private String returnForensicsJson;

    @Column(name = "confirmed_at")
    private LocalDateTime confirmedAt;

    @Column(name = "last_status_check_at")
    private LocalDateTime lastStatusCheckAt;

    @Column(name = "reconciliation_attempts", nullable = false)
    private int reconciliationAttempts;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public String getCheckoutSessionId() {
        return checkoutSessionId;
    }

    public void setCheckoutSessionId(String checkoutSessionId) {
        this.checkoutSessionId = checkoutSessionId;
    }

    public String getMerchantTxnId() {
        return merchantTxnId;
    }

    public void setMerchantTxnId(String merchantTxnId) {
        this.merchantTxnId = merchantTxnId;
    }

    public String getMerchantUniqueId() {
        return merchantUniqueId;
    }

    public void setMerchantUniqueId(String merchantUniqueId) {
        this.merchantUniqueId = merchantUniqueId;
    }

    public String getGatewayTransactionId() {
        return gatewayTransactionId;
    }

    public void setGatewayTransactionId(String gatewayTransactionId) {
        this.gatewayTransactionId = gatewayTransactionId;
    }

    public String getGateway() {
        return gateway;
    }

    public void setGateway(String gateway) {
        this.gateway = gateway;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getRawInitiateResponse() {
        return rawInitiateResponse;
    }

    public void setRawInitiateResponse(String rawInitiateResponse) {
        this.rawInitiateResponse = rawInitiateResponse;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getGatewayStatus() {
        return gatewayStatus;
    }

    public void setGatewayStatus(String gatewayStatus) {
        this.gatewayStatus = gatewayStatus;
    }

    public String getReasonCode() {
        return reasonCode;
    }

    public void setReasonCode(String reasonCode) {
        this.reasonCode = reasonCode;
    }

    public String getDetailedMessage() {
        return detailedMessage;
    }

    public void setDetailedMessage(String detailedMessage) {
        this.detailedMessage = detailedMessage;
    }

    public String getRawCallbackPayload() {
        return rawCallbackPayload;
    }

    public void setRawCallbackPayload(String rawCallbackPayload) {
        this.rawCallbackPayload = rawCallbackPayload;
    }

    public String getRawStatusResponse() {
        return rawStatusResponse;
    }

    public void setRawStatusResponse(String rawStatusResponse) {
        this.rawStatusResponse = rawStatusResponse;
    }

    public String getReturnForensicsJson() {
        return returnForensicsJson;
    }

    public void setReturnForensicsJson(String returnForensicsJson) {
        this.returnForensicsJson = returnForensicsJson;
    }

    public LocalDateTime getConfirmedAt() {
        return confirmedAt;
    }

    public void setConfirmedAt(LocalDateTime confirmedAt) {
        this.confirmedAt = confirmedAt;
    }

    public LocalDateTime getLastStatusCheckAt() {
        return lastStatusCheckAt;
    }

    public void setLastStatusCheckAt(LocalDateTime lastStatusCheckAt) {
        this.lastStatusCheckAt = lastStatusCheckAt;
    }

    public int getReconciliationAttempts() {
        return reconciliationAttempts;
    }

    public void setReconciliationAttempts(int reconciliationAttempts) {
        this.reconciliationAttempts = reconciliationAttempts;
    }
}
