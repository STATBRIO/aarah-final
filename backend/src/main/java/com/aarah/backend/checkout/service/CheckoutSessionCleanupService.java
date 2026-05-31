package com.aarah.backend.checkout.service;

import com.aarah.backend.checkout.entity.CheckoutSession;
import com.aarah.backend.checkout.enums.CheckoutSessionStatus;
import com.aarah.backend.checkout.repository.CheckoutSessionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CheckoutSessionCleanupService {

    private static final Logger log = LoggerFactory.getLogger(CheckoutSessionCleanupService.class);

    private final CheckoutSessionRepository checkoutSessionRepository;

    public CheckoutSessionCleanupService(CheckoutSessionRepository checkoutSessionRepository) {
        this.checkoutSessionRepository = checkoutSessionRepository;
    }

    @Transactional
    public int expireStaleSessions() {
        LocalDateTime now = LocalDateTime.now();
        List<CheckoutSession> stale = checkoutSessionRepository.findByStatusAndExpiresAtBefore(
                CheckoutSessionStatus.OPEN, now);
        stale.addAll(checkoutSessionRepository.findByStatusAndExpiresAtBefore(
                CheckoutSessionStatus.PAYMENT_PENDING, now));

        int count = 0;
        for (CheckoutSession session : stale) {
            if (session.getStatus() == CheckoutSessionStatus.COMPLETED) {
                continue;
            }
            session.setStatus(CheckoutSessionStatus.EXPIRED);
            session.setUpdatedAt(now);
            checkoutSessionRepository.save(session);
            count++;
            log.info("Expired checkout session sessionId={} userId={}", session.getSessionId(), session.getUserId());
        }
        return count;
    }
}
