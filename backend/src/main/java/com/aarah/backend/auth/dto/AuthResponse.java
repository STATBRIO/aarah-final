package com.aarah.backend.auth.dto;

/**
 * AuthResponse
 *
 * <p>
 * Response returned after successful
 * authentication or registration.
 */
public class AuthResponse {

    /**
     * JWT authentication token.
     */
    private String token;

    /**
     * Logged-in user email.
     */
    private String email;

    /**
     * User full name.
     */
    private String name;

    public AuthResponse() {}

    public AuthResponse(String token, String email, String name) {
        this.token = token;
        this.email = email;
        this.name = name;
    }

    public String getToken() {
        return token;
    }

    public String getEmail() {
        return email;
    }

    public String getName() {
        return name;
    }
}