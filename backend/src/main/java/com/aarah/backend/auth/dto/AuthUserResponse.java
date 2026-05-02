package com.aarah.backend.auth.dto;

/**
 * User payload returned by authentication endpoints.
 */
public class AuthUserResponse {

    private Long id;
    private String firstName;
    private String lastName;
    private String email;
    private String phoneNumber;
    private String role;
    private String status;
    private Boolean phoneVerified;

    public AuthUserResponse(Long id, String firstName, String lastName, String email,
                            String phoneNumber, String role, String status, Boolean phoneVerified) {
        this.id = id;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phoneNumber = phoneNumber;
        this.role = role;
        this.status = status;
        this.phoneVerified = phoneVerified;
    }

    public Long getId() {
        return id;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public String getRole() {
        return role;
    }

    public String getStatus() {
        return status;
    }

    public Boolean getPhoneVerified() {
        return phoneVerified;
    }
}
