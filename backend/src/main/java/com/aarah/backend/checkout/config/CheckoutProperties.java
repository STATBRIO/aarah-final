package com.aarah.backend.checkout.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Checkout / payment orchestration settings (backward-compatible defaults).
 */
@ConfigurationProperties(prefix = "checkout")
public class CheckoutProperties {

    /**
     * When true, payment page uses checkout sessions; orders are created on webhook success only.
     * When false (default), legacy order-first flow with idempotency protections.
     */
    private boolean useCheckoutSessions = false;

    /**
     * Reuse an existing unpaid PENDING order for the same cart fingerprint within this window (minutes).
     */
    private int idempotencyWindowMinutes = 30;

    /**
     * Auto-cancel unpaid PENDING orders older than this (hours).
     */
    private int abandonedOrderTtlHours = 24;

    /**
     * Checkout session expiry (minutes) before payment must complete.
     */
    private int sessionTtlMinutes = 60;

    /**
     * Cron for abandoned-order cleanup (default: every hour).
     */
    private String abandonedCleanupCron = "0 0 * * * *";

    /**
     * Shared secret for PayGlocal webhook (optional; if blank, webhook auth is disabled — dev only).
     */
    private String payglocalWebhookSecret = "";

    /**
     * If true, skip creating admin "New Order" notification until payment succeeds.
     */
    private boolean deferAdminNotificationUntilPaid = false;

    public boolean isUseCheckoutSessions() {
        return useCheckoutSessions;
    }

    public void setUseCheckoutSessions(boolean useCheckoutSessions) {
        this.useCheckoutSessions = useCheckoutSessions;
    }

    public int getIdempotencyWindowMinutes() {
        return idempotencyWindowMinutes;
    }

    public void setIdempotencyWindowMinutes(int idempotencyWindowMinutes) {
        this.idempotencyWindowMinutes = idempotencyWindowMinutes;
    }

    public int getAbandonedOrderTtlHours() {
        return abandonedOrderTtlHours;
    }

    public void setAbandonedOrderTtlHours(int abandonedOrderTtlHours) {
        this.abandonedOrderTtlHours = abandonedOrderTtlHours;
    }

    public int getSessionTtlMinutes() {
        return sessionTtlMinutes;
    }

    public void setSessionTtlMinutes(int sessionTtlMinutes) {
        this.sessionTtlMinutes = sessionTtlMinutes;
    }

    public String getAbandonedCleanupCron() {
        return abandonedCleanupCron;
    }

    public void setAbandonedCleanupCron(String abandonedCleanupCron) {
        this.abandonedCleanupCron = abandonedCleanupCron;
    }

    public String getPayglocalWebhookSecret() {
        return payglocalWebhookSecret;
    }

    public void setPayglocalWebhookSecret(String payglocalWebhookSecret) {
        this.payglocalWebhookSecret = payglocalWebhookSecret;
    }

    public boolean isDeferAdminNotificationUntilPaid() {
        return deferAdminNotificationUntilPaid;
    }

    public void setDeferAdminNotificationUntilPaid(boolean deferAdminNotificationUntilPaid) {
        this.deferAdminNotificationUntilPaid = deferAdminNotificationUntilPaid;
    }
}
