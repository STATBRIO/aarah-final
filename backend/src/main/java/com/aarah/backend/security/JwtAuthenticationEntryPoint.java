package com.aarah.backend.security;

import com.aarah.backend.common.api.ApiResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * JwtAuthenticationEntryPoint
 *
 * Handles unauthorized access attempts.
 */
@Component
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException)
            throws IOException, ServletException {
        
        System.out.println("[JWT EntryPoint] Unauthorized access to: " + request.getRequestURI() + " | Error: " + authException.getMessage());

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");

        String errorMessage = "Invalid or missing authentication token for: " + request.getRequestURI() + " (Error: " + authException.getMessage() + ")";
        ApiResponse<Object> apiResponse =
                ApiResponse.error(errorMessage, null);

        new ObjectMapper().writeValue(response.getOutputStream(), apiResponse);
    }
}