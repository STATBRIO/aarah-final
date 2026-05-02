package com.aarah.backend.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * ChangePasswordRequest
 *
 * <p>
 * DTO used when a logged-in user wants to change password.
 */
public class ChangePasswordRequest {

    /**
     * Current password of the user
     */
    @NotBlank(message = "Old password is required")
    private String oldPassword;

    /**
     * New password
     */
    @NotBlank(message = "New password is required")
    @Size(min = 8, message = "Password must be at least 8 characters")
    private String newPassword;

    public String getOldPassword() {
        return oldPassword;
    }

    public void setOldPassword(String oldPassword) {
        this.oldPassword = oldPassword;
    }

    public String getNewPassword() {
        return newPassword;
    }

    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }
}