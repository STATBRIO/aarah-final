package com.aarah.backend.exception;

/**
 * BadRequestException
 *
 * <p>
 * Thrown when client sends invalid input data.
 * 400 validation issue
 *
 * Example:
 * - Invalid email
 * - Missing required fields
 */
public class BadRequestException extends RuntimeException {

    /**
     * Constructor with error message.
     *
     * @param message validation error message
     */
    public BadRequestException(String message) {
        super(message);
    }
}