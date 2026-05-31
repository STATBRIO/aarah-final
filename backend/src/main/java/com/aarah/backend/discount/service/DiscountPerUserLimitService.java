package com.aarah.backend.discount.service;

import com.aarah.backend.discount.entity.Discount;
import com.aarah.backend.discount.entity.DiscountCustomerUsage;
import com.aarah.backend.discount.repository.DiscountCustomerUsageRepository;
import com.aarah.backend.discount.repository.DiscountRepository;
import com.aarah.backend.discount.repository.OrderDiscountRedemptionRepository;
import com.aarah.backend.exception.BadRequestException;
import com.aarah.backend.order.entity.Order;
import com.aarah.backend.order.enums.PaymentStatus;
import com.aarah.backend.order.repository.OrderRepository;
import com.aarah.backend.user.entity.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Resolves and enforces per-customer coupon limits.
 * Every coupon is one-time per authenticated customer unless {@link Discount#getPerUserLimit()} is set higher.
 */
@Service
public class DiscountPerUserLimitService {

    private static final Logger log = LoggerFactory.getLogger(DiscountPerUserLimitService.class);

    private final DiscountCustomerUsageRepository customerUsageRepository;
    private final OrderRepository orderRepository;
    private final DiscountRepository discountRepository;
    private final OrderDiscountRedemptionRepository redemptionRepository;

    public DiscountPerUserLimitService(DiscountCustomerUsageRepository customerUsageRepository,
                                       OrderRepository orderRepository,
                                       DiscountRepository discountRepository,
                                       OrderDiscountRedemptionRepository redemptionRepository) {
        this.customerUsageRepository = customerUsageRepository;
        this.orderRepository = orderRepository;
        this.discountRepository = discountRepository;
        this.redemptionRepository = redemptionRepository;
    }

    public Integer effectivePerUserLimit(Discount discount) {
        if (discount == null) {
            return null;
        }
        if (discount.getPerUserLimit() != null && discount.getPerUserLimit() > 0) {
            return discount.getPerUserLimit();
        }
        return 1;
    }

    public boolean requiresAuthenticatedCustomer(Discount discount) {
        return effectivePerUserLimit(discount) != null;
    }

    public boolean hasCustomerReachedLimit(Discount discount, Long userId) {
        return hasCustomerReachedLimit(discount, userId, null);
    }

    public boolean hasCustomerReachedLimit(Discount discount, Long userId, Long excludeOrderId) {
        Integer limit = effectivePerUserLimit(discount);
        if (limit == null || userId == null) {
            return false;
        }
        long uses = countCustomerRedemptions(discount.getId(), userId, excludeOrderId);
        boolean reached = uses >= limit;
        logCouponDecision(discount, userId, excludeOrderId, limit, uses, reached ? "limit_reached" : "allowed");
        return reached;
    }

    @Transactional
    public void reserveCustomerUsage(Discount discount, User user) {
        reserveCustomerUsage(discount, user, null);
    }

    @Transactional
    public void reserveCustomerUsage(Discount discount, User user, Long excludeOrderId) {
        if (discount == null || user == null || effectivePerUserLimit(discount) == null) {
            return;
        }
        if (hasCustomerReachedLimit(discount, user.getId(), excludeOrderId)) {
            throw new BadRequestException("You have already used this coupon");
        }
        if (customerUsageRepository.existsByDiscount_IdAndUser_Id(discount.getId(), user.getId())) {
            log.debug(
                    "coupon_usage_reserve_idempotent discountId={} code={} userId={}",
                    discount.getId(),
                    discount.getCode(),
                    user.getId());
            return;
        }
        try {
            customerUsageRepository.save(new DiscountCustomerUsage(discount, user));
            log.info(
                    "coupon_usage_reserved discountId={} code={} userId={} excludeOrderId={}",
                    discount.getId(),
                    discount.getCode(),
                    user.getId(),
                    excludeOrderId);
        } catch (DataIntegrityViolationException ex) {
            log.warn(
                    "coupon_usage_reserve_conflict discountId={} code={} userId={}",
                    discount.getId(),
                    discount.getCode(),
                    user.getId());
            throw new BadRequestException("You have already used this coupon");
        }
    }

    @Transactional
    public void releaseCustomerUsageIfUnpaid(Order order) {
        if (order == null || order.getUser() == null || order.getAppliedDiscountId() == null) {
            return;
        }
        if (order.getPaymentStatus() == PaymentStatus.SUCCESS) {
            return;
        }
        Discount discount = discountRepository.findById(order.getAppliedDiscountId()).orElse(null);
        if (discount == null || effectivePerUserLimit(discount) == null) {
            return;
        }
        if (isIrreversiblePerUserConsumption(discount)) {
            long qualifyingOrders = orderRepository.countNonCancelledDiscountUses(
                    order.getUser().getId(), discount.getId());
            if (qualifyingOrders > 0) {
                log.info(
                        "coupon_usage_release_skipped_irreversible discountId={} userId={} orderId={}",
                        discount.getId(),
                        order.getUser().getId(),
                        order.getId());
                return;
            }
        }
        customerUsageRepository.deleteByDiscount_IdAndUser_Id(order.getAppliedDiscountId(), order.getUser().getId());
        log.info(
                "coupon_usage_released_unpaid discountId={} code={} userId={} orderId={}",
                discount.getId(),
                discount.getCode(),
                order.getUser().getId(),
                order.getId());
    }

    public boolean isIrreversiblePerUserConsumption(Discount discount) {
        Integer limit = effectivePerUserLimit(discount);
        return limit != null && limit == 1;
    }

    private long countCustomerRedemptions(Long discountId, Long userId, Long excludeOrderId) {
        long qualifyingOrders = excludeOrderId == null
                ? orderRepository.countNonCancelledDiscountUses(userId, discountId)
                : orderRepository.countNonCancelledDiscountUsesExcludingOrder(userId, discountId, excludeOrderId);
        long activeRedemptions = excludeOrderId == null
                ? redemptionRepository.countActiveByUserIdAndDiscountId(userId, discountId)
                : redemptionRepository.countActiveByUserIdAndDiscountIdExcludingOrder(userId, discountId, excludeOrderId);
        if (excludeOrderId != null) {
            return Math.max(qualifyingOrders, activeRedemptions);
        }
        long usageRows = customerUsageRepository.countByDiscount_IdAndUser_Id(discountId, userId);
        return Math.max(Math.max(usageRows, qualifyingOrders), activeRedemptions);
    }

    private void logCouponDecision(Discount discount,
                                   Long userId,
                                   Long excludeOrderId,
                                   Integer limit,
                                   long usageCount,
                                   String decision) {
        log.info(
                "coupon_per_user_decision discountId={} code={} userId={} perUserLimit={} oncePerCustomer={} excludeOrderId={} usageCount={} decision={}",
                discount.getId(),
                discount.getCode(),
                userId,
                discount.getPerUserLimit(),
                discount.getOncePerCustomer(),
                excludeOrderId,
                usageCount,
                decision);
    }
}
