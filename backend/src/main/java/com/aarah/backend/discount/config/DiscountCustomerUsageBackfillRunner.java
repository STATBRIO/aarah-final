package com.aarah.backend.discount.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Idempotent startup backfill when Flyway is not enabled (ddl-auto=update deployments).
 */
@Component
public class DiscountCustomerUsageBackfillRunner {

    private static final Logger log = LoggerFactory.getLogger(DiscountCustomerUsageBackfillRunner.class);

    private final JdbcTemplate jdbcTemplate;

    public DiscountCustomerUsageBackfillRunner(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void backfillFromPaidOrders() {
        try {
            int inserted = jdbcTemplate.update("""
                    INSERT INTO discount_customer_usage (discount_id, user_id, redeemed_at)
                    SELECT DISTINCT o.applied_discount_id, o.user_id, COALESCE(o.updated_at, o.created_at, NOW())
                    FROM orders o
                    JOIN discounts d ON d.id = o.applied_discount_id
                    WHERE o.applied_discount_id IS NOT NULL
                      AND o.user_id IS NOT NULL
                      AND o.payment_status = 'SUCCESS'
                      AND (
                          d.per_user_limit IS NOT NULL
                          OR d.once_per_customer IS TRUE
                          OR upper(d.code) LIKE 'WELCOME%%'
                      )
                    ON CONFLICT (discount_id, user_id) DO NOTHING
                    """);
            if (inserted > 0) {
                log.info("Backfilled {} discount_customer_usage rows from paid orders", inserted);
            }
        } catch (Exception ex) {
            log.warn("Discount customer usage backfill skipped or failed: {}", ex.getMessage());
        }
    }
}
