package com.aarah.backend.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Request DTO for sending OTP to an email address.
 * <p>
 * This is the first step in the authentication flow.
 * User provides email address and system triggers OTP via EmailJS.
 */
public class SendOtpRequest {

    /**
     * User's email address.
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