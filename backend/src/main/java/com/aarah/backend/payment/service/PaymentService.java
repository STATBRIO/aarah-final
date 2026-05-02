package com.aarah.backend.payment.service;

import com.aarah.backend.cart.entity.Cart;
import com.aarah.backend.cart.repository.CartItemRepository;
import com.aarah.backend.cart.repository.CartRepository;
import com.aarah.backend.order.entity.Order;
import com.aarah.backend.order.enums.PaymentStatus;
import com.aarah.backend.order.repository.OrderRepository;
import com.aarah.backend.order.service.OrderService;
import com.aarah.backend.payment.dto.PaymentCreateOrderRequest;
import com.aarah.backend.payment.dto.PaymentInitiateRequest;
import com.aarah.backend.payment.dto.PaymentResponse;
import com.aarah.backend.payment.dto.PaymentVerifyRequest;
import com.aarah.backend.user.entity.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Mock payment flow; replace gateway calls with Mejor Pay when ready.
 */
@Service
public class PaymentService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final OrderService orderService;
    /**
     * @param orderRepository     orders
     * @param cartRepository      carts
     * @param cartItemRepository  cart lines
     * @param orderService        order status updates after payment
     */
    public PaymentService(OrderRepository orderRepository,
                          CartRepository cartRepository,
                          CartItemRepository cartItemRepository,
                          OrderService orderService) {
        this.orderRepository = orderRepository;
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.orderService = orderService;
    }

    /**
     * Starts checkout for an order (mock redirect URL).
     *
     * @param request initiate payload
     * @param user    payer
     * @return mock payment URL and status
     */
    public PaymentResponse createOrder(PaymentCreateOrderRequest request, User user) {
        return initiatePayment(toLegacy(request), user);
    }

    /**
     * Legacy alias used by tests; prefer {@link #createOrder(PaymentCreateOrderRequest, User)}.
     */
    public PaymentResponse initiatePayment(PaymentInitiateRequest request, User user) {

        Order order = orderRepository.findByOrderNumber(request.getOrderNumber())
                .orElseThrow(() -> new RuntimeException("Order not found"));

        if (!order.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("Access denied for this order");
        }

        if (order.getPaymentStatus() == PaymentStatus.SUCCESS) {
            throw new RuntimeException("Payment already completed");
        }

        PaymentResponse response = new PaymentResponse();
        response.setOrderNumber(order.getOrderNumber());
        response.setPaymentStatus(order.getPaymentStatus().name());
        response.setPaymentUrl("https://dummy-payment-gateway.com/pay/" + order.getOrderNumber());

        return response;
    }

    /**
     * Verifies payment (mock always succeeds unless extended).
     *
     * @param request verification payload
     * @return updated status
     */
    @Transactional
    public PaymentResponse verifyPayment(PaymentVerifyRequest request) {

        Order order = orderRepository.findByOrderNumber(request.getOrderNumber())
                .orElseThrow(() -> new RuntimeException("Order not found"));

        boolean isValid = simulatePaymentVerification(request);

        if (!isValid) {
            order.setPaymentStatus(PaymentStatus.FAILED);
        } else {
            orderService.markOrderConfirmedAfterPayment(order);
            clearUserCart(order.getUser());
        }

        orderRepository.save(order);

        PaymentResponse response = new PaymentResponse();
        response.setOrderNumber(order.getOrderNumber());
        response.setPaymentStatus(order.getPaymentStatus().name());
        response.setPaymentUrl(null);

        return response;
    }

    private static PaymentInitiateRequest toLegacy(PaymentCreateOrderRequest request) {
        PaymentInitiateRequest r = new PaymentInitiateRequest();
        r.setOrderNumber(request.getOrderNumber());
        return r;
    }

    private boolean simulatePaymentVerification(PaymentVerifyRequest request) {
        return true;
    }

    private void clearUserCart(User user) {

        Cart cart = cartRepository.findByUser(user)
                .orElse(null);

        if (cart != null) {
            cartItemRepository.deleteByCart(cart);
        }
    }
}
