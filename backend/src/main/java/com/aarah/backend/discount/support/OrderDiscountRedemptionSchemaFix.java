package com.aarah.backend.discount.support;

import com.aarah.backend.discount.repository.OrderDiscountRedemptionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ensures legacy {@code order_discount_redemptions.status} rows are safe to load (ACTIVE default).
 */
@Component
@Order(0)
public class OrderDiscountRedemptionSchemaFix implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(OrderDiscountRedemptionSchemaFix.class);

    private final OrderDiscountRedemptionRepository redemptionRepository;

    public OrderDiscountRedemptionSchemaFix(OrderDiscountRedemptionRepository redemptionRepository) {
        this.redemptionRepository = redemptionRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        int updated = redemptionRepository.backfillBlankRedemptionStatuses();
        log.info("order_discount_redemptions status backfill (idempotent): {} row(s) updated", updated);
    }
}
