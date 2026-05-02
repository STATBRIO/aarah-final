package com.aarah.backend.exception;

/**
 * Thrown when the request conflicts with the current resource state (HTTP 409).
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
