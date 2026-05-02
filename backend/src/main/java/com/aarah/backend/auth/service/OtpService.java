package com.aarah.backend.auth.service;

import com.aarah.backend.auth.enums.OtpPurpose;

/**
 * OtpService
 *
 * <p>
 * Defines operations for sending and verifying OTP.
 * This abstraction allows switching between different
 * providers (MSG91, Twilio, etc.) without changing business logic.
 */
public interface OtpService {

    /**
     * Sends OTP to the given identifier (email or phone).
     *
     * @param identifier user's identifier (e.g. email)
     */
    void sendOtp(String identifier, OtpPurpose purpose);

    /**
     * Verifies the OTP entered by the user.
     *
     * @param identifier user's identifier
     * @param otp        OTP entered by user
     * @return true if OTP is valid, false otherwise
     */
    boolean verifyOtp(String identifier, String otp, OtpPurpose purpose);

    /**
     * Invalidates OTP state for an identifier+purpose pair.
     */
    void invalidateOtp(String identifier, OtpPurpose purpose);
}