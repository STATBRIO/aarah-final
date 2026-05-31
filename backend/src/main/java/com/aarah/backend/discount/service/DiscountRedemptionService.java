package com.aarah.backend.discount.service;

import com.aarah.backend.discount.entity.Discount;
import com.aarah.backend.discount.entity.DiscountCustomerUsage;
import com.aarah.backend.discount.enums.DiscountType;
import com.aarah.backend.discount.metrics.DiscountObservation;
import com.aarah.backend.discount.repository.DiscountCustomerUsageRepository;
import com.aarah.backend.discount.repository.DiscountRepository;
import com.aarah.backend.discount.repository.OrderDiscountRedemptionRepository;
import com.aarah.backend.discount.service.DiscountPerUserLimitService;
import com.aarah.backend.order.entity.Order;
import com.aarah.backend.order.enums.PaymentStatus;
import com.aarah.backend.user.entity.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.LocalDateTime;

/**
 * Idempotent, order-linked coupon usage — runs after payment success (gateway) or COD / admin confirmation.
 */
@Service
public class DiscountRedemptionService {

    private static final Logger log = LoggerFactory.getLogger(DiscountRedemptionService.class);

    private final OrderDiscountRedemptionRepository redemptionRepository;
    private final DiscountRepository discountRepository;
    private final DiscountCustomerUsageRepository customerUsageRepository;
    private final DiscountObservation observation;
    private final DiscountPerUserLimitService discountPerUserLimitService;

    public DiscountRedemptionService(OrderDiscountRedemptionRepository redemptionRepository,
                                     DiscountRepository discountRepository,
                                     DiscountCustomerUsageRepository customerUsageRepository,
                                     DiscountObservation observation,
                                     DiscountPerUserLimitService discountPerUserLimitService) {
        this.redemptionRepository = redemptionRepository;
        this.discountRepository = discountRepository;
        this.customerUsageRepository = customerUsageRepository;
        this.observation = observation;
        this.discountPerUserLimitService = discountPerUserLimitService;
    }

    /**
     * Records global / per-customer usage once per order after the order is paid or confirmed for collection.
     * Safe under retries: unique {@code order_id} prevents double counting.
     */
    @Transactional(propagation = Propagation.REQUIRED)
    public void redeemAfterSuccessfulPayment(Order order) {
        Long discountId = order.getAppliedDiscountId();
        if (discountId == null) {
            return;
        }
        if (order.getId() == null) {
            log.warn("METRIC discount_rejected reason=order_not_persisted");
            observation.recordDiscountRejected("order_not_persisted", "n_a");
            return;
        }
        if (order.getPaymentStatus() != PaymentStatus.SUCCESS) {
            String t = typeTagForDiscountId(discountId);
            log.warn("Skip redemption: payment not SUCCESS orderId={} status={}", order.getId(), order.getPaymentStatus());
            observation.recordDiscountRejected("payment_not_success", t);
            return;
        }

        Discount discount = discountRepository.findById(discountId).orElse(null);
        if (discount == null) {
            log.warn("METRIC discount_rejected reason=discount_row_missing orderId={} discountId={}",
                    order.getId(), discountId);
            observation.recordDiscountRejected("discount_row_missing", "n_a");
            return;
        }

        String typeName = discount.getType() != null ? discount.getType().name() : "n_a";
        Timestamp ts = Timestamp.valueOf(LocalDateTime.now());
        int inserted = redemptionRepository.insertIgnoreConflict(order.getId(), discountId, ts);
        if (inserted == 0) {
            log.warn("Duplicate redemption attempt ignored (idempotent) orderId={} code={}", order.getId(), discount.getCode());
            observation.recordDuplicateRedemptionAttempt(typeName);
            return;
        }

        int bumped = discountRepository.incrementUsedCountIfUnderLimit(discountId);
        if (bumped != 1) {
            redemptionRepository.deleteByOrderId(order.getId());
            log.warn("usage_limit_exceeded at redemption discountId={} code={} orderId={}",
                    discountId, discount.getCode(), order.getId());
            observation.recordUsageLimitExceeded(typeName);
            return;
        }

        User user = order.getUser();
        if (discountPerUserLimitService.effectivePerUserLimit(discount) != null && user != null) {
            if (!customerUsageRepository.existsByDiscount_IdAndUser_Id(discountId, user.getId())) {
                try {
                    customerUsageRepository.save(new DiscountCustomerUsage(discount, user));
                } catch (DataIntegrityViolationException ex) {
                    log.warn("once-per-customer row conflict discountId={} userId={} orderId={}",
                            discountId, user.getId(), order.getId());
                }
            }
        }

        boolean freeShipping = discount.getType() == DiscountType.FREE_SHIPPING;
        log.info("Coupon redemption recorded code={} orderId={} discountId={} type={} freeShipping={}",
                discount.getCode(), order.getId(), discountId, discount.getType(), freeShipping);
        observation.recordDiscountApplied(typeName, freeShipping);
    }

    /**
     * On cancel/refund/return: mark redemption REVERSED at most once; decrement usedCount only when the DB transition happened.
     */
    @Transactional(propagation = Propagation.REQUIRED)
    public void reverseRedemptionIfApplicable(Order order) {
        Long discountId = order.getAppliedDiscountId();
        if (discountId == null || order.getId() == null) {
            return;
        }

        Timestamp ts = Timestamp.valueOf(LocalDateTime.now());
        if (!redemptionRepository.markReversedIfActiveChangedState(order.getId(), ts)) {
            log.debug("Reversal requested but no ACTIVE redemption row to reverse (never redeemed or already REVERSED) orderId={} discountId={}",
                    order.getId(), discountId);
            return;
        }

        int dec = discountRepository.decrementUsedCountIfPositive(discountId);
        if (dec == 0) {
            log.warn("Reversal: redemption row was ACTIVE but discount used_count was 0 discountId={} orderId={}",
                    discountId, order.getId());
        }

        Discount discount = discountRepository.findById(discountId).orElse(null);
        User user = order.getUser();
        if (discount != null && user != null && discountPerUserLimitService.effectivePerUserLimit(discount) != null) {
            if (!discountPerUserLimitService.isIrreversiblePerUserConsumption(discount)) {
                customerUsageRepository.deleteByDiscount_IdAndUser_Id(discountId, user.getId());
            } else {
                log.info(
                        "coupon_usage_retained_after_reversal discountId={} code={} userId={} orderId={}",
                        discountId,
                        discount.getCode(),
                        user.getId(),
                        order.getId());
            }
        }

        String typeName = discount != null && discount.getType() != null ? discount.getType().name() : "n_a";
        log.info("Coupon redemption reversed orderId={} discountId={}", order.getId(), discountId);
        observation.recordReversal(typeName);
    }

    private String typeTagForDiscountId(Long discountId) {
        return discountRepository.findById(discountId)
                .map(d -> d.getType() != null ? d.getType().name() : "n_a")
                .orElse("n_a");
    }
}
