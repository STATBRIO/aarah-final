package com.aarah.backend.checkout.scheduler;

import com.aarah.backend.checkout.service.CheckoutSessionCleanupService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class CheckoutSessionCleanupScheduler {

    private static final Logger log = LoggerFactory.getLogger(CheckoutSessionCleanupScheduler.class);

    private final CheckoutSessionCleanupService cleanupService;

    public CheckoutSessionCleanupScheduler(CheckoutSessionCleanupService cleanupService) {
        this.cleanupService = cleanupService;
    }

    @Scheduled(cron = "${checkout.session-cleanup-cron:0 15 * * * *}")
    public void expireSessions() {
        int expired = cleanupService.expireStaleSessions();
        if (expired > 0) {
            log.info("Checkout session cleanup expired {} sessions", expired);
        }
    }
}
