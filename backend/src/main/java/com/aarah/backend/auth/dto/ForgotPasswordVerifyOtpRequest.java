package com.aarah.backend.auth.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * ForgotPasswordVerifyOtpRequest
 *
 * <p>
 * DTO used to verify OTP during forgot password flow.
 */
public class ForgotPasswordVerifyOtpRequest {

    @NotBlank(message = "Email is required")
    @jakarta.validation.constraints.Email(message = "Invalid email format")
    private String email;

    /**
     * OTP entered by user
     */
    @NotBlank(message = "OTP is required")
    private String otp;

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getOtp() {
        return otp;
    }

    public void setOtp(String otp) {
        this.otp = otp;
    }
}