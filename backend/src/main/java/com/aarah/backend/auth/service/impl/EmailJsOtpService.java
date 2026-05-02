package com.aarah.backend.auth.service.impl;

import com.aarah.backend.auth.entity.OtpCode;
import com.aarah.backend.auth.enums.OtpPurpose;
import com.aarah.backend.auth.repository.OtpCodeRepository;
import com.aarah.backend.exception.BadRequestException;
import com.aarah.backend.auth.service.OtpService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Calendar;
import java.util.Map;

/**
 * Implementation of OtpService using EmailJS REST API.
 */
@Slf4j
@Service
public class EmailJsOtpService implements OtpService {

    @Value("${emailjs.api.url}")
    private String apiUrl;

    @Value("${emailjs.service_id}")
    private String serviceId;

    @Value("${emailjs.template_id}")
    private String templateId;

    @Value("${emailjs.public_key}")
    private String publicKey;

    @Value("${emailjs.private_key}")
    private String privateKey;

    @Value("${emailjs.logo_url}")
    private String logoUrl;

    @Value("${emailjs.brand_name}")
    private String brandName;

    @Value("${emailjs.tagline}")
    private String tagline;

    private static final int OTP_TTL_MINUTES = 10;
    private static final int MAX_ATTEMPTS = 3;
    private static final int ATTEMPT_WINDOW_MINUTES = 15;

    private final RestTemplate restTemplate = new RestTemplate();
    private final OtpCodeRepository otpCodeRepository;

    public EmailJsOtpService(OtpCodeRepository otpCodeRepository) {
        this.otpCodeRepository = otpCodeRepository;
    }

    @Override
    @Transactional
    public void sendOtp(String email, OtpPurpose purpose) {
        String normalizedEmail = email.trim().toLowerCase();

        String otp = generateOtp();
        OtpCode existing = otpCodeRepository.findByIdentifierAndPurpose(normalizedEmail, purpose);
        Instant now = Instant.now();
        int carriedAttempts = 0;
        Instant windowStartedAt = now;
        
        if (existing != null && existing.getAttemptWindowStartedAt() != null &&
                now.isBefore(existing.getAttemptWindowStartedAt().plus(ATTEMPT_WINDOW_MINUTES, ChronoUnit.MINUTES))) {
            carriedAttempts = existing.getAttemptCount() == null ? 0 : existing.getAttemptCount();
            windowStartedAt = existing.getAttemptWindowStartedAt();
            if (carriedAttempts >= MAX_ATTEMPTS) {
                throw new BadRequestException("Too many OTP attempts. Try again later.");
            }
        }

        // Invalidate previous OTP entries for this identifier+purpose
        otpCodeRepository.deleteByIdentifierAndPurpose(normalizedEmail, purpose);
        
        OtpCode row = new OtpCode(
                normalizedEmail,
                otp,
                now.plus(OTP_TTL_MINUTES, ChronoUnit.MINUTES),
                purpose
        );
        row.setAttemptCount(carriedAttempts);
        row.setAttemptWindowStartedAt(windowStartedAt);
        otpCodeRepository.save(row);

        // Send Email via EmailJS REST API
        sendEmailJsRequest(normalizedEmail, otp);

        log.info("event=otp_send email={} purpose={} result=success", normalizedEmail, purpose);
    }

    private void sendEmailJsRequest(String toEmail, String otp) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> templateParams = new java.util.HashMap<>();
        templateParams.put("brand_name", brandName);
        templateParams.put("tagline", tagline);
        templateParams.put("logo_url", logoUrl);
        templateParams.put("otp_code", otp);
        templateParams.put("otp_validity", String.valueOf(OTP_TTL_MINUTES));
        templateParams.put("year", String.valueOf(Calendar.getInstance().get(Calendar.YEAR)));
        templateParams.put("to_email", toEmail);
        templateParams.put("email", toEmail);
        templateParams.put("user_email", toEmail);
        templateParams.put("bg_color", "#FAFAFA");
        templateParams.put("primary_dark", "#191919");
        templateParams.put("container_width", "600px");
        templateParams.put("padding_desktop", "40px 30px");

        Map<String, Object> body = Map.of(
                "service_id", serviceId,
                "template_id", templateId,
                "user_id", publicKey,
                "accessToken", privateKey,
                "template_params", templateParams
        );

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

        log.debug("EmailJS Request Body: {}", body);

        try {
            ResponseEntity<String> response = restTemplate.postForEntity(apiUrl, request, String.class);
            if (!response.getStatusCode().is2xxSuccessful()) {
                log.error("EmailJS error: status={} body={}", response.getStatusCode(), response.getBody());
                throw new RuntimeException("Failed to send OTP via EmailJS: " + response.getBody());
            }
        } catch (Exception e) {
            log.error("Failed to call EmailJS API", e);
            throw new RuntimeException("Email delivery service unavailable");
        }
    }

    @Override
    @Transactional
    public boolean verifyOtp(String identifier, String otp, OtpPurpose purpose) {
        String normalized = identifier.trim().toLowerCase();
        OtpCode row = otpCodeRepository.findByIdentifierAndPurpose(normalized, purpose);

        if (row == null) return false;

        Instant now = Instant.now();
        Instant windowStart = row.getAttemptWindowStartedAt() == null ? now : row.getAttemptWindowStartedAt();
        
        if (now.isAfter(windowStart.plus(ATTEMPT_WINDOW_MINUTES, ChronoUnit.MINUTES))) {
            row.setAttemptCount(0);
            row.setAttemptWindowStartedAt(now);
            otpCodeRepository.save(row);
        }

        if (row.getAttemptCount() != null && row.getAttemptCount() >= MAX_ATTEMPTS) {
            log.info("event=otp_verify email={} purpose={} result=fail reason=attempt_limit", normalized, purpose);
            return false;
        }

        if (now.isAfter(row.getExpiresAt())) {
            log.info("event=otp_verify email={} purpose={} result=fail reason=expired", normalized, purpose);
            return false;
        }

        if (!row.getCode().equals(otp)) {
            log.info("event=otp_verify email={} purpose={} result=fail reason=code_mismatch", normalized, purpose);
            int attempts = row.getAttemptCount() == null ? 0 : row.getAttemptCount();
            row.setAttemptCount(attempts + 1);
            otpCodeRepository.save(row);
            return false;
        }

        log.info("event=otp_verify email={} purpose={} result=success", normalized, purpose);
        otpCodeRepository.deleteByIdentifierAndPurpose(normalized, purpose);
        return true;
    }

    @Override
    @Transactional
    public void invalidateOtp(String identifier, OtpPurpose purpose) {
        otpCodeRepository.deleteByIdentifierAndPurpose(identifier.trim().toLowerCase(), purpose);
    }

    private String generateOtp() {
        return String.valueOf((int) (Math.random() * 900000) + 100000);
    }

    @Scheduled(fixedDelayString = "${auth.otp.cleanup.interval.ms:600000}")
    @Transactional
    public void cleanupExpiredOtps() {
        int deleted = otpCodeRepository.deleteByExpiresAtBefore(Instant.now());
        if (deleted > 0) {
            log.info("event=otp_cleanup result=success reason=expired_rows_deleted count={}", deleted);
        }
    }
}
