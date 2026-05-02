package com.aarah.backend.exception;

/**
 * Thrown when an authenticated user attempts an action on a resource they do not own.
 */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
