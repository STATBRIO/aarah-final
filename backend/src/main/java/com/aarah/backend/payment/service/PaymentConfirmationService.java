package com.aarah.backend.payment.service;

import com.aarah.backend.cart.entity.Cart;
import com.aarah.backend.cart.repository.CartItemRepository;
import com.aarah.backend.cart.repository.CartRepository;
import com.aarah.backend.checkout.entity.CheckoutSession;
import com.aarah.backend.checkout.repository.CheckoutSessionRepository;
import com.aarah.backend.checkout.service.OrderFulfillmentService;
import com.aarah.backend.order.entity.Order;
import com.aarah.backend.order.enums.PaymentStatus;
import com.aarah.backend.order.repository.OrderRepository;
import com.aarah.backend.order.service.OrderService;
import com.aarah.backend.user.entity.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Idempotent order confirmation after PayGlocal Status API verification.
 */
@Service
public class PaymentConfirmationService {

    private static final Logger log = LoggerFactory.getLogger(PaymentConfirmationService.class);

    private final OrderRepository orderRepository;
    private final CheckoutSessionRepository checkoutSessionRepository;
    private final OrderService orderService;
    private final OrderFulfillmentService orderFulfillmentService;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;

    public PaymentConfirmationService(OrderRepository orderRepository,
                                        CheckoutSessionRepository checkoutSessionRepository,
                                        OrderService orderService,
                                        OrderFulfillmentService orderFulfillmentService,
                                        CartRepository cartRepository,
                                        CartItemRepository cartItemRepository) {
        this.orderRepository = orderRepository;
        this.checkoutSessionRepository = checkoutSessionRepository;
        this.orderService = orderService;
        this.orderFulfillmentService = orderFulfillmentService;
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
    }

    @Transactional
    public Order confirmPayment(String merchantTxnId, String gatewayTransactionId) {
        if (merchantTxnId == null || merchantTxnId.isBlank()) {
            throw new IllegalArgumentException("merchantTxnId is required");
        }
        String txnId = merchantTxnId.trim();
        log.info("Confirming payment merchantTxnId={} gid={}", txnId, gatewayTransactionId);

        if (txnId.startsWith("CS-")) {
            Order order = orderFulfillmentService.fulfillCheckoutSession(txnId, gatewayTransactionId);
            clearCartForUser(order.getUser());
            log.info("Payment confirm applied orderNumber={}", order.getOrderNumber());
            return order;
        }

        Order order = orderRepository.findByOrderNumber(txnId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + txnId));

        if (order.getPaymentStatus() == PaymentStatus.SUCCESS) {
            log.info("Payment already confirmed orderNumber={}", order.getOrderNumber());
            return order;
        }

        orderService.markOrderConfirmedAfterPayment(order);
        clearCartForUser(order.getUser());
        log.info("Payment confirm applied orderNumber={}", order.getOrderNumber());
        return order;
    }

    @Transactional
    public void markPaymentFailed(String merchantTxnId) {
        if (merchantTxnId == null || merchantTxnId.isBlank()) {
            return;
        }
        String txnId = merchantTxnId.trim();
        log.info("Marking payment failed merchantTxnId={}", txnId);

        if (txnId.startsWith("CS-")) {
            checkoutSessionRepository.findBySessionId(txnId).ifPresent(session -> {
                // Session stays open/pending; no order row created
                log.info("Checkout session payment failed sessionId={}", txnId);
            });
            return;
        }

        orderRepository.findByOrderNumber(txnId).ifPresent(order -> {
            if (order.getPaymentStatus() != PaymentStatus.SUCCESS) {
                order.setPaymentStatus(PaymentStatus.FAILED);
                order.setUpdatedAt(LocalDateTime.now());
                orderRepository.save(order);
            }
        });
    }

    private void clearCartForUser(User user) {
        Cart cart = cartRepository.findByUser(user).orElse(null);
        if (cart != null) {
            cartItemRepository.deleteByCart(cart);
            log.info("Cart cleared after payment userId={}", user.getId());
        }
    }

}
