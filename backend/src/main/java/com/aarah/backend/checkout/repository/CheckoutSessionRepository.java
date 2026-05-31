package com.aarah.backend.checkout.repository;

import com.aarah.backend.checkout.entity.CheckoutSession;
import com.aarah.backend.checkout.enums.CheckoutSessionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CheckoutSessionRepository extends JpaRepository<CheckoutSession, Long> {

    Optional<CheckoutSession> findBySessionId(String sessionId);

    Optional<CheckoutSession> findFirstByUserIdAndCartFingerprintAndStatusInAndCreatedAtAfterOrderByCreatedAtDesc(
            Long userId,
            String cartFingerprint,
            List<CheckoutSessionStatus> statuses,
            LocalDateTime createdAt);

    Optional<CheckoutSession> findFirstByUserIdAndIdempotencyKeyAndCreatedAtAfterOrderByCreatedAtDesc(
            Long userId,
            String idempotencyKey,
            LocalDateTime createdAt);

    List<CheckoutSession> findByStatusAndExpiresAtBefore(CheckoutSessionStatus status, LocalDateTime expiresAt);
}
