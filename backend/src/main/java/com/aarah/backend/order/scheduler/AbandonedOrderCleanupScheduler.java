package com.aarah.backend.order.scheduler;

import com.aarah.backend.checkout.config.CheckoutProperties;
import com.aarah.backend.order.service.AbandonedOrderCleanupService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Cancels stale unpaid PENDING orders and restores inventory.
 */
@Component
public class AbandonedOrderCleanupScheduler {

    private static final Logger log = LoggerFactory.getLogger(AbandonedOrderCleanupScheduler.class);

    private final AbandonedOrderCleanupService cleanupService;
    private final CheckoutProperties checkoutProperties;

    public AbandonedOrderCleanupScheduler(AbandonedOrderCleanupService cleanupService,
                                          CheckoutProperties checkoutProperties) {
        this.cleanupService = cleanupService;
        this.checkoutProperties = checkoutProperties;
    }

    @Scheduled(cron = "${checkout.abandoned-cleanup-cron:0 0 * * * *}")
    public void cleanupAbandonedOrders() {
        log.debug(
                "Abandoned order cleanup starting (ttlHours={})",
                checkoutProperties.getAbandonedOrderTtlHours());
        int cancelled = cleanupService.cancelAbandonedUnpaidOrders();
        if (cancelled > 0) {
            log.info("Abandoned order cleanup cancelled {} unpaid PENDING orders", cancelled);
        }
    }
}
