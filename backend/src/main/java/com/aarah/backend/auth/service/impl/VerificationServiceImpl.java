package com.aarah.backend.auth.service.impl;

import com.aarah.backend.auth.service.VerificationService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory implementation of VerificationService.
 *
 * <p>
 * Stores verified identifiers (e.g. email) temporarily with expiry.
 * This should be replaced with Redis in production.
 */
@Service
public class VerificationServiceImpl implements VerificationService {

    /**
     * Store identifier → expiryTime
     */
    private final Map<String, LocalDateTime> verificationStore = new ConcurrentHashMap<>();

    /**
     * Expiry duration in minutes
     */
    private static final int EXPIRY_MINUTES = 10;

    /**
     * Marks identifier as verified with expiry.
     */
    @Override
    public void markVerified(String identifier) {
        verificationStore.put(
                identifier,
                LocalDateTime.now().plusMinutes(EXPIRY_MINUTES)
        );
    }

    /**
     * Checks if identifier is verified and not expired.
     */
    @Override
    public boolean isVerified(String identifier) {

        LocalDateTime expiry = verificationStore.get(identifier);

        if (expiry == null) {
            return false;
        }

        if (expiry.isBefore(LocalDateTime.now())) {
            verificationStore.remove(identifier); // cleanup expired
            return false;
        }

        return true;
    }

    /**
     * Clears verification after successful usage.
     */
    @Override
    public void clearVerification(String identifier) {
        verificationStore.remove(identifier);
    }
}