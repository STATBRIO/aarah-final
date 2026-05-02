package com.aarah.backend.auth.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * ForgotPasswordRequest
 *
 * <p>
 * DTO used to initiate forgot password flow.
 * User provides email or phone number.
 */
public class ForgotPasswordRequest {

    /**
     * Email address of the user.
     */
    @NotBlank(message = "Email is required")
    @jakarta.validation.constraints.Email(message = "Invalid email format")
    private String email;

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}