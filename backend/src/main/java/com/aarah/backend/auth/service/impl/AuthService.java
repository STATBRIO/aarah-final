package com.aarah.backend.auth.service.impl;

import com.aarah.backend.auth.dto.*;
import com.aarah.backend.auth.enums.OtpPurpose;
import com.aarah.backend.auth.service.OtpService;
import com.aarah.backend.auth.service.VerificationService;
import com.aarah.backend.exception.BadRequestException;
import com.aarah.backend.role.entity.Role;
import com.aarah.backend.role.repository.RoleRepository;
import com.aarah.backend.security.CustomUserDetailsService;
import com.aarah.backend.security.JwtService;
import com.aarah.backend.user.entity.User;
import com.aarah.backend.user.enums.UserStatus;
import com.aarah.backend.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Handles authentication and password management flows.
 */
@Service
public class AuthService {
    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final CustomUserDetailsService customUserDetailsService;
    private final VerificationService verificationService;
    private final OtpService otpService;

    public AuthService(UserRepository userRepository, RoleRepository roleRepository,
                       PasswordEncoder passwordEncoder, JwtService jwtService,
                       CustomUserDetailsService customUserDetailsService,
                       VerificationService verificationService, OtpService otpService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.customUserDetailsService = customUserDetailsService;
        this.verificationService = verificationService;
        this.otpService = otpService;
    }

    public void register(RegisterRequest request) {
        String normalizedEmail = normalizeEmail(request.getEmail());
        String normalizedPhone = normalizePhone(request.getPhoneNumber());
        validatePasswordStrength(request.getPassword());

        User existingByEmail = userRepository.findByEmail(normalizedEmail).orElse(null);
        User existingByPhone = userRepository.findByPhoneNumber(normalizedPhone).orElse(null);
        if (existingByEmail != null && existingByPhone != null
                && !existingByEmail.getId().equals(existingByPhone.getId())) {
            throw new BadRequestException("An account with this email or phone number already exists. Please sign in instead.");
        }
        User existing = existingByEmail != null ? existingByEmail : existingByPhone;
        if (existing != null) {
            if (existing.getStatus() == UserStatus.PENDING_VERIFICATION) {
                otpService.sendOtp(existing.getEmail(), OtpPurpose.REGISTER);
                return;
            }
            throw new BadRequestException("An account with this email or phone number already exists. Please sign in instead.");
        }

        Role role = roleRepository.findByName("USER")
                .orElseThrow(() -> new BadRequestException("Role USER not found"));

        String[] parts = splitName(request.getName());
        User user = new User();
        user.setFirstName(parts[0]);
        user.setLastName(parts[1]);
        user.setEmail(normalizedEmail);
        user.setPhoneNumber(normalizedPhone);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(role);
        user.setPhoneVerified(false);
        user.setStatus(UserStatus.PENDING_VERIFICATION);
        try {
            userRepository.save(user);
        } catch (DataIntegrityViolationException ex) {
            throw new BadRequestException("An account with this email or phone number already exists. Please sign in instead.");
        }

        otpService.sendOtp(user.getEmail(), OtpPurpose.REGISTER);
    }

    public void resendRegistrationOtp(SendOtpRequest request) {
        User user = userRepository.findByEmail(normalizeEmail(request.getEmail()))
                .orElseThrow(() -> new BadRequestException("User not found"));
        if (user.getStatus() != UserStatus.PENDING_VERIFICATION) {
            throw new BadRequestException("Account is already verified");
        }
        otpService.sendOtp(user.getEmail(), OtpPurpose.REGISTER);
    }

    public LoginResponse verifyRegistrationOtp(VerifyOtpRequest request) {
        User user = userRepository.findByEmail(normalizeEmail(request.getEmail()))
                .orElseThrow(() -> new BadRequestException("User not found"));
        if (user.getStatus() != UserStatus.PENDING_VERIFICATION) {
            throw new BadRequestException("Account is already verified");
        }
        boolean valid = otpService.verifyOtp(user.getEmail(), request.getOtp(), OtpPurpose.REGISTER);
        if (!valid) {
            throw new BadRequestException("Invalid or expired OTP");
        }
        user.setPhoneVerified(true); // Keeping for compatibility, acts as email verified
        user.setStatus(UserStatus.ACTIVE);
        userRepository.save(user);
        log.info("event=auth_status_change result=success reason=registration_verified userId={} status={}",
                user.getId(), user.getStatus());
        return issueTokenFor(user);
    }

    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail().trim().toLowerCase())
                .orElseThrow(() -> new BadRequestException("Invalid credentials"));
        ensureActive(user);
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            log.warn("event=auth_login result=fail reason=invalid_password userId={}", user.getId());
            throw new BadRequestException("Invalid credentials");
        }
        log.info("event=auth_login result=success reason=email_password userId={} role={}",
                user.getId(), user.getRole().getName());
        return issueTokenFor(user);
    }

    public void sendLoginOtp(SendOtpRequest request) {
        User user = userRepository.findByEmail(normalizeEmail(request.getEmail()))
                .orElseThrow(() -> new BadRequestException("Invalid credentials"));
        ensureActive(user);
        otpService.sendOtp(user.getEmail(), OtpPurpose.LOGIN);
    }

    public LoginResponse emailOtpLogin(VerifyOtpRequest request) {
        User user = userRepository.findByEmail(normalizeEmail(request.getEmail()))
                .orElseThrow(() -> new BadRequestException("Invalid credentials"));
        ensureActive(user);
        boolean valid = otpService.verifyOtp(user.getEmail(), request.getOtp(), OtpPurpose.LOGIN);
        if (!valid) {
            log.warn("event=auth_login result=fail reason=otp_invalid userId={}", user.getId());
            throw new BadRequestException("Invalid or expired OTP");
        }
        log.info("event=auth_login result=success reason=email_otp userId={} role={}",
                user.getId(), user.getRole().getName());
        return issueTokenFor(user);
    }

    public LoginResponse adminLogin(LoginRequest request) {
        String email = normalizeEmail(request.getEmail());
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> {
                    log.warn("event=admin_login_debug result=fail reason=user_not_found email={}", email);
                    return new BadRequestException("Invalid credentials");
                });
        log.info("event=admin_login_debug result=found userId={} role={} status={} phoneVerified={}",
                user.getId(),
                user.getRole() != null ? user.getRole().getName() : "null",
                user.getStatus(),
                user.getPhoneVerified());
        ensureActive(user);
        if (user.getRole() == null || !"ADMIN".equalsIgnoreCase(user.getRole().getName())) {
            log.warn("event=admin_login_debug result=fail reason=role_mismatch userId={} role={}",
                    user.getId(),
                    user.getRole() != null ? user.getRole().getName() : "null");
            throw new BadRequestException("Invalid credentials");
        }
        boolean passwordMatches = passwordEncoder.matches(request.getPassword(), user.getPassword());
        log.info("event=admin_login_debug result=password_check userId={} passwordMatch={}",
                user.getId(), passwordMatches);
        if (!passwordMatches) {
            throw new BadRequestException("Invalid credentials");
        }
        log.info("event=auth_login result=success reason=admin_email_password userId={} role={}",
                user.getId(), user.getRole().getName());
        return issueTokenFor(user);
    }

    public void sendForgotPasswordOtp(ForgotPasswordRequest request) {
        User user;
        try {
            user = resolveByIdentifier(request.getEmail());
        } catch (BadRequestException ex) {
            return;
        }
        if (user == null) {
            return;
        }
        otpService.sendOtp(user.getEmail(), OtpPurpose.RESET);
    }

    public void verifyForgotPasswordOtp(ForgotPasswordVerifyOtpRequest request) {
        User user = resolveByIdentifier(request.getEmail());
        if (user == null) {
            throw new BadRequestException("Invalid credentials");
        }
        boolean valid = otpService.verifyOtp(user.getEmail(), request.getOtp(), OtpPurpose.RESET);
        if (!valid) {
            throw new BadRequestException("Invalid or expired OTP");
        }
        verificationService.markVerified(user.getEmail());
    }

    public void resetPassword(ResetPasswordRequest request) {
        validatePasswordStrength(request.getNewPassword());
        User user = resolveByIdentifier(request.getEmail());
        if (user == null) {
            throw new BadRequestException("Invalid credentials");
        }
        if (!verificationService.isVerified(user.getEmail())) {
            throw new BadRequestException("OTP not verified or expired");
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
        otpService.invalidateOtp(user.getEmail(), OtpPurpose.RESET);
        verificationService.clearVerification(user.getEmail());
        log.info("event=password_reset result=success reason=user_reset userId={}", user.getId());
    }

    public void changePassword(ChangePasswordRequest request, String email) {
        validatePasswordStrength(request.getNewPassword());
        User user = userRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new BadRequestException("User not found"));
        ensureActive(user);
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new BadRequestException("Old password is incorrect");
        }
        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new BadRequestException("New password must be different from old password");
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }

    public void sendAdminForgotPasswordOtp(ForgotPasswordRequest request) {
        User admin;
        try {
            admin = resolveAdminByIdentifier(request.getEmail());
        } catch (BadRequestException ex) {
            return;
        }
        if (admin == null) {
            return;
        }
        otpService.sendOtp(admin.getEmail(), OtpPurpose.RESET);
    }

    public void verifyAdminForgotPasswordOtp(ForgotPasswordVerifyOtpRequest request) {
        User admin = resolveAdminByIdentifier(request.getEmail());
        if (admin == null) {
            throw new BadRequestException("Invalid credentials");
        }
        boolean valid = otpService.verifyOtp(admin.getEmail(), request.getOtp(), OtpPurpose.RESET);
        if (!valid) {
            throw new BadRequestException("Invalid or expired OTP");
        }
        verificationService.markVerified(admin.getEmail());
    }

    public void resetAdminPassword(ResetPasswordRequest request) {
        validatePasswordStrength(request.getNewPassword());
        User admin = resolveAdminByIdentifier(request.getEmail());
        if (admin == null) {
            throw new BadRequestException("Invalid credentials");
        }
        if (!verificationService.isVerified(admin.getEmail())) {
            throw new BadRequestException("OTP not verified or expired");
        }
        admin.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(admin);
        otpService.invalidateOtp(admin.getEmail(), OtpPurpose.RESET);
        verificationService.clearVerification(admin.getEmail());
        log.info("event=password_reset result=success reason=admin_reset userId={} role=ADMIN", admin.getId());
    }

    public void changeAdminPassword(ChangePasswordRequest request, String email) {
        validatePasswordStrength(request.getNewPassword());
        User admin = userRepository.findByEmail(normalizeEmail(email))
                .orElseThrow(() -> new BadRequestException("Invalid credentials"));
        ensureAdminActive(admin);
        if (!passwordEncoder.matches(request.getOldPassword(), admin.getPassword())) {
            throw new BadRequestException("Invalid credentials");
        }
        if (passwordEncoder.matches(request.getNewPassword(), admin.getPassword())) {
            throw new BadRequestException("New password must be different from old password");
        }
        admin.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(admin);
    }

    private LoginResponse issueTokenFor(User user) {
        UserDetails userDetails = customUserDetailsService.loadUserByUsername(user.getEmail());
        String token = jwtService.generateToken(userDetails, user);
        return new LoginResponse(token, mapAuthUser(user));
    }

    private AuthUserResponse mapAuthUser(User user) {
        return new AuthUserResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getPhoneNumber(),
                user.getRole().getName(),
                user.getStatus().name(),
                user.getPhoneVerified()
        );
    }

    private User resolveByIdentifier(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            return null;
        }
        String normalized = identifier.trim().toLowerCase();
        if (normalized.contains("@")) {
            return userRepository.findByEmail(normalized).orElse(null);
        }
        return userRepository.findByPhoneNumber(normalizePhone(identifier)).orElse(null);
    }

    private void ensureActive(User user) {
        if (user.getStatus() != UserStatus.ACTIVE) {
            if (user.getStatus() == UserStatus.BLOCKED) {
                log.warn("event=auth_access result=deny reason=blocked userId={}", user.getId());
            } else {
                log.warn("event=auth_access result=deny reason=non_active userId={} status={}",
                        user.getId(), user.getStatus());
            }
            throw new BadRequestException("Invalid credentials");
        }
    }

    private void ensureAdminActive(User user) {
        ensureActive(user);
        if (user.getRole() == null || !"ADMIN".equalsIgnoreCase(user.getRole().getName())) {
            throw new BadRequestException("Invalid credentials");
        }
    }

    private String[] splitName(String name) {
        String[] parts = name == null ? new String[0] : name.trim().split("\\s+", 2);
        if (parts.length == 0 || parts[0].isBlank()) {
            throw new BadRequestException("Name is required");
        }
        return new String[]{parts[0], parts.length > 1 ? parts[1] : ""};
    }

    private String normalizeEmail(String email) {
        if (email == null) {
            throw new BadRequestException("Invalid email");
        }
        String normalized = email.trim().toLowerCase();
        if (!normalized.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new BadRequestException("Invalid email");
        }
        return normalized;
    }

    private String normalizePhone(String phone) {
        if (phone == null) {
            throw new BadRequestException("Invalid phone number");
        }
        String normalized = phone.replaceAll("\\s+", "").replaceFirst("^\\+91", "");
        if (normalized.startsWith("91") && normalized.length() == 12) {
            normalized = normalized.substring(2);
        }
        if (!normalized.matches("\\d{10}")) {
            throw new BadRequestException("Invalid phone number");
        }
        return normalized;
    }

    private void validatePasswordStrength(String password) {
        if (password == null || password.length() < 8) {
            throw new BadRequestException("Password must be at least 8 characters");
        }
        if (!password.matches(".*[A-Z].*") || !password.matches(".*[a-z].*") || !password.matches(".*\\d.*")) {
            throw new BadRequestException("Password must contain uppercase, lowercase, and a number");
        }
    }

    private User resolveAdminByIdentifier(String identifier) {
        User user = resolveByIdentifier(identifier);
        if (user == null) {
            return null;
        }
        if (user.getRole() == null || !"ADMIN".equalsIgnoreCase(user.getRole().getName())) {
            return null;
        }
        if (user.getStatus() != UserStatus.ACTIVE) {
            return null;
        }
        return user;
    }
}
