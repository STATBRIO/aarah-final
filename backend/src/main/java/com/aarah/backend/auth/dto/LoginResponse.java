package com.aarah.backend.auth.dto;

/**
 * LoginResponse
 *
 * <p>
 * DTO returned after successful authentication.
 * It contains the JWT token that the client will use
 * for accessing protected APIs.
 */
public class LoginResponse {

    /**
     * JWT token used for authenticated API requests.
     */
    private String token;
    private AuthUserResponse user;

    public LoginResponse(String token, AuthUserResponse user) {
        this.token = token;
        this.user = user;
    }

    /**
     * Returns the generated JWT token.
     *
     * @return authentication token
     */
    public String getToken() {
        return token;
    }

    /**
     * Sets the JWT token.
     *
     * @param token authentication token
     */
    public void setToken(String token) {
        this.token = token;
    }

    public AuthUserResponse getUser() {
        return user;
    }

    public void setUser(AuthUserResponse user) {
        this.user = user;
    }
}