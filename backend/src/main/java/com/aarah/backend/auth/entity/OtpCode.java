package com.aarah.backend.auth.entity;

import com.aarah.backend.auth.enums.OtpPurpose;
import jakarta.persistence.*;

import java.time.Instant;

/**
 * Persisted OTP for identity verification, with expiry.
 */
@Entity
@Table(name = "otp_codes", uniqueConstraints = {
        @UniqueConstraint(name = "uk_otp_id_purpose", columnNames = {"identifier", "purpose"})
}, indexes = {
        @Index(name = "idx_otp_id", columnList = "identifier"),
        @Index(name = "idx_otp_id_purpose", columnList = "identifier,purpose")
})
public class OtpCode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "identifier", nullable = false, length = 100)
    private String identifier;

    @Column(name = "code", nullable = false, length = 10)
    private String code;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "attempt_count", nullable = false)
    private Integer attemptCount = 0;

    @Column(name = "attempt_window_started_at", nullable = false)
    private Instant attemptWindowStartedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "purpose", nullable = false, length = 16)
    private OtpPurpose purpose;

    public OtpCode() {
    }

    /**
     * Creates a new OTP row.
     *
     * @param identifier normalized email or phone
     * @param code       otp digits
     * @param expiresAt  expiry instant
     */
    public OtpCode(String identifier, String code, Instant expiresAt, OtpPurpose purpose) {
        this.identifier = identifier;
        this.code = code;
        this.expiresAt = expiresAt;
        this.purpose = purpose;
        this.createdAt = Instant.now();
        this.attemptWindowStartedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getIdentifier() {
        return identifier;
    }

    public void setIdentifier(String identifier) {
        this.identifier = identifier;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Integer getAttemptCount() {
        return attemptCount;
    }

    public void setAttemptCount(Integer attemptCount) {
        this.attemptCount = attemptCount;
    }

    public Instant getAttemptWindowStartedAt() {
        return attemptWindowStartedAt;
    }

    public void setAttemptWindowStartedAt(Instant attemptWindowStartedAt) {
        this.attemptWindowStartedAt = attemptWindowStartedAt;
    }

    public OtpPurpose getPurpose() {
        return purpose;
    }

    public void setPurpose(OtpPurpose purpose) {
        this.purpose = purpose;
    }
}
