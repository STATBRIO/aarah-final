package com.aarah.backend.payment.scheduler;

import com.aarah.backend.payment.payglocal.config.PayGlocalProperties;
import com.aarah.backend.payment.payglocal.service.PayGlocalGatewayService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Reconciles INITIATED/PENDING PayGlocal payments via Status API (missed callbacks, browser close, delays).
 */
@Component
public class PaymentReconciliationScheduler {

    private static final Logger log = LoggerFactory.getLogger(PaymentReconciliationScheduler.class);

    private final PayGlocalGatewayService payGlocalGatewayService;
    private final PayGlocalProperties payGlocalProperties;

    public PaymentReconciliationScheduler(PayGlocalGatewayService payGlocalGatewayService,
                                          PayGlocalProperties payGlocalProperties) {
        this.payGlocalGatewayService = payGlocalGatewayService;
        this.payGlocalProperties = payGlocalProperties;
    }

    @Scheduled(cron = "${payglocal.reconciliation-cron:0 */12 * * * *}")
    public void reconcileStalePayments() {
        if (!payGlocalProperties.isEnabled()) {
            return;
        }
        String apiKey = payGlocalProperties.getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            log.debug("PayGlocal reconciliation skipped: PAYGLOCAL_API_KEY not configured");
            return;
        }
        LocalDateTime cutoff = resolveCutoff();
        int maxAttempts = Math.max(1, payGlocalProperties.getReconciliationMaxAttempts());
        try {
            log.debug("PayGlocal reconciliation scheduler running cutoff={} maxAttempts={}", cutoff, maxAttempts);
            payGlocalGatewayService.reconcileStalePayments(cutoff, maxAttempts);
        } catch (Exception ex) {
            log.error("PayGlocal reconciliation scheduler failed", ex);
        }
    }

    private LocalDateTime resolveCutoff() {
        int ageSeconds = payGlocalProperties.getReconciliationMinAgeSeconds();
        if (ageSeconds > 0) {
            return LocalDateTime.now().minusSeconds(ageSeconds);
        }
        return LocalDateTime.now().minusMinutes(Math.max(1, payGlocalProperties.getReconciliationMinAgeMinutes()));
    }
}
