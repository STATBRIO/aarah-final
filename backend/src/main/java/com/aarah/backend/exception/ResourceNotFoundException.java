package com.aarah.backend.exception;

/**
 * ResourceNotFoundException
 *
 * <p>
 * This exception is thrown when a requested resource
 * does not exist in the database.
 * 404 resource missing
 *
 * Example:
 * - Product not found
 * - User not found
 * - Order not found
 */
public class ResourceNotFoundException extends RuntimeException {

    /**
     * Constructor with message.
     *
     * @param message error message
     */
    public ResourceNotFoundException(String message) {
        super(message);
    }
}