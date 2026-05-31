package com.aarah.backend.order.service;

import com.aarah.backend.checkout.config.CheckoutProperties;
import com.aarah.backend.order.entity.Order;
import com.aarah.backend.order.enums.OrderStatus;
import com.aarah.backend.order.enums.PaymentStatus;
import com.aarah.backend.order.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AbandonedOrderCleanupService {

    private static final Logger log = LoggerFactory.getLogger(AbandonedOrderCleanupService.class);

    private final OrderRepository orderRepository;
    private final OrderService orderService;
    private final CheckoutProperties checkoutProperties;

    public AbandonedOrderCleanupService(OrderRepository orderRepository,
                                        @Lazy OrderService orderService,
                                        CheckoutProperties checkoutProperties) {
        this.orderRepository = orderRepository;
        this.orderService = orderService;
        this.checkoutProperties = checkoutProperties;
    }

    @Transactional
    public int cancelAbandonedUnpaidOrders() {
        int ttlHours = Math.max(1, checkoutProperties.getAbandonedOrderTtlHours());
        LocalDateTime cutoff = LocalDateTime.now().minusHours(ttlHours);
        List<Order> abandoned = orderRepository.findAbandonedUnpaidPending(cutoff);
        int count = 0;
        for (Order order : abandoned) {
            if (order.getStatus() != OrderStatus.PENDING
                    || order.getPaymentStatus() != PaymentStatus.PENDING) {
                continue;
            }
            try {
                log.info(
                        "Cancelling abandoned unpaid order orderNumber={} createdAt={}",
                        order.getOrderNumber(),
                        order.getCreatedAt());
                orderService.cancelOrderByAdmin(order.getOrderNumber());
                count++;
            } catch (Exception ex) {
                log.warn("Failed to cancel abandoned order {}", order.getOrderNumber(), ex);
            }
        }
        return count;
    }
}
