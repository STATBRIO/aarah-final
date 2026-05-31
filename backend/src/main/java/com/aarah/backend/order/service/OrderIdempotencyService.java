package com.aarah.backend.order.service;

import com.aarah.backend.checkout.config.CheckoutProperties;
import com.aarah.backend.order.entity.Order;
import com.aarah.backend.order.enums.OrderStatus;
import com.aarah.backend.order.enums.PaymentStatus;
import com.aarah.backend.order.repository.OrderRepository;
import com.aarah.backend.user.entity.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Prevents duplicate unpaid orders for the same checkout attempt.
 */
@Service
public class OrderIdempotencyService {

    private static final Logger log = LoggerFactory.getLogger(OrderIdempotencyService.class);

    private final OrderRepository orderRepository;
    private final CheckoutProperties checkoutProperties;

    public OrderIdempotencyService(OrderRepository orderRepository, CheckoutProperties checkoutProperties) {
        this.orderRepository = orderRepository;
        this.checkoutProperties = checkoutProperties;
    }

    @Transactional(readOnly = true)
    public Optional<Order> findReusablePendingOrder(User user, String cartFingerprint, String idempotencyKey) {
        LocalDateTime since = LocalDateTime.now()
                .minusMinutes(Math.max(1, checkoutProperties.getIdempotencyWindowMinutes()));

        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            Optional<Order> byKey = orderRepository
                    .findFirstByUserAndIdempotencyKeyAndStatusAndPaymentStatusAndCreatedAtAfterOrderByCreatedAtDesc(
                            user,
                            idempotencyKey.trim(),
                            OrderStatus.PENDING,
                            PaymentStatus.PENDING,
                            since);
            if (byKey.isPresent()) {
                log.info(
                        "Order idempotency HIT by key userId={} orderNumber={} key={}",
                        user.getId(),
                        byKey.get().getOrderNumber(),
                        idempotencyKey);
                return byKey;
            }
        }

        if (cartFingerprint == null || cartFingerprint.isBlank()) {
            return Optional.empty();
        }

        Optional<Order> byFingerprint = orderRepository
                .findFirstByUserAndStatusAndPaymentStatusAndCartFingerprintAndCreatedAtAfterOrderByCreatedAtDesc(
                        user,
                        OrderStatus.PENDING,
                        PaymentStatus.PENDING,
                        cartFingerprint,
                        since);
        byFingerprint.ifPresent(order -> log.info(
                "Order idempotency HIT by cart fingerprint userId={} orderNumber={} fingerprint={}",
                user.getId(),
                order.getOrderNumber(),
                cartFingerprint));
        return byFingerprint;
    }
}
