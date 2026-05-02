package com.aarah.backend.auth.controller;

import com.aarah.backend.auth.dto.LoginRequest;
import com.aarah.backend.auth.dto.LoginResponse;
import com.aarah.backend.auth.dto.*;
import com.aarah.backend.auth.service.impl.AuthService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletRequest;
import com.aarah.backend.exception.BadRequestException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.time.Instant;

/**
 * Authentication entrypoints under {@code /api/auth}.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthApiController {

    private final AuthService authService;

    // Simple IP-based rate limiter: max 5 OTP requests per IP per minute
    private static final ConcurrentHashMap<String, RateLimitData> otpRateLimits = new ConcurrentHashMap<>();

    private static class RateLimitData {
        AtomicInteger count = new AtomicInteger(1);
        Instant windowStart = Instant.now();
    }

    private void enforceOtpRateLimit(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty()) {
            ip = request.getRemoteAddr();
        }
        
        Instant now = Instant.now();
        RateLimitData data = otpRateLimits.compute(ip, (key, current) -> {
            if (current == null || now.isAfter(current.windowStart.plusSeconds(60))) {
                RateLimitData newData = new RateLimitData();
                return newData;
            }
            current.count.incrementAndGet();
            return current;
        });

        if (data.count.get() > 5) {
            throw new BadRequestException("Too many OTP requests from this IP. Please try again after a minute.");
        }
    }

    /**
     * @param authService auth business logic
     */
    public AuthApiController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * Admin email/password login → JWT.
     *
     * @param request credentials
     * @return token wrapper
     */
    @PostMapping("/admin/login")
    public LoginResponse adminLogin(@Valid @RequestBody LoginRequest request) {
        return authService.adminLogin(request);
    }

    @PostMapping("/register")
    public void register(@Valid @RequestBody RegisterRequest request) {
        authService.register(request);
    }

    @PostMapping("/register/resend-otp")
    public void resendRegisterOtp(@Valid @RequestBody SendOtpRequest payload, HttpServletRequest request) {
        enforceOtpRateLimit(request);
        authService.resendRegistrationOtp(payload);
    }

    @PostMapping("/register/verify-otp")
    public LoginResponse verifyRegisterOtp(@Valid @RequestBody VerifyOtpRequest request) {
        return authService.verifyRegistrationOtp(request);
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/email-otp/send-otp")
    public void sendEmailOtp(@Valid @RequestBody SendOtpRequest payload, HttpServletRequest request) {
        enforceOtpRateLimit(request);
        authService.sendLoginOtp(payload);
    }

    /**
     * Verifies Email OTP and returns a JWT.
     *
     * @param request email + otp
     * @return token wrapper
     */
    @PostMapping("/email-otp/verify-otp")
    public LoginResponse verifyEmailOtp(@Valid @RequestBody VerifyOtpRequest request) {
        return authService.emailOtpLogin(request);
    }

    @PostMapping("/password/forgot/send-otp")
    public void sendForgotOtp(@Valid @RequestBody ForgotPasswordRequest payload, HttpServletRequest request) {
        enforceOtpRateLimit(request);
        authService.sendForgotPasswordOtp(payload);
    }

    @PostMapping("/password/forgot/verify-otp")
    public void verifyForgotOtp(@Valid @RequestBody ForgotPasswordVerifyOtpRequest request) {
        authService.verifyForgotPasswordOtp(request);
    }

    @PostMapping("/password/forgot/reset")
    public void resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
    }

    @PostMapping("/password/change")
    public void changePassword(@Valid @RequestBody ChangePasswordRequest request, Authentication authentication) {
        authService.changePassword(request, authentication.getName());
    }

    @PostMapping("/admin/password/forgot/send-otp")
    public void sendAdminForgotOtp(@Valid @RequestBody ForgotPasswordRequest payload, HttpServletRequest request) {
        enforceOtpRateLimit(request);
        authService.sendAdminForgotPasswordOtp(payload);
    }

    @PostMapping("/admin/password/forgot/verify-otp")
    public void verifyAdminForgotOtp(@Valid @RequestBody ForgotPasswordVerifyOtpRequest request) {
        authService.verifyAdminForgotPasswordOtp(request);
    }

    @PostMapping("/admin/password/forgot/reset")
    public void resetAdminPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetAdminPassword(request);
    }

    @PostMapping("/admin/password/change")
    public void changeAdminPassword(@Valid @RequestBody ChangePasswordRequest request, Authentication authentication) {
        authService.changeAdminPassword(request, authentication.getName());
    }
}
