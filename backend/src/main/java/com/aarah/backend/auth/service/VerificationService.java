package com.aarah.backend.auth.service;

/**
 * VerificationService
 *
 * <p>
 * Manages temporary verification state of identifiers (e.g. email)
 * after successful OTP verification.
 */
public interface VerificationService {

    /**
     * Marks an identifier as verified.
     *
     * @param identifier user's identifier
     */
    void markVerified(String identifier);

    /**
     * Checks if an identifier is verified.
     *
     * @param identifier user's identifier
     * @return true if verified and not expired
     */
    boolean isVerified(String identifier);

    /**
     * Removes verification after use (optional cleanup).
     *
     * @param identifier user's identifier
     */
    void clearVerification(String identifier);
}