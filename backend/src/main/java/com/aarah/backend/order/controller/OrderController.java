package com.aarah.backend.order.controller;

import com.aarah.backend.order.dto.OrderRequest;
import com.aarah.backend.order.dto.OrderResponse;
import com.aarah.backend.order.dto.OrderTrackingResponse;
import com.aarah.backend.order.service.OrderService;
import com.aarah.backend.user.entity.User;
import com.aarah.backend.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * Checkout: creates an order from the persisted cart.
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private static final Logger log = LoggerFactory.getLogger(OrderController.class);

    private final OrderService orderService;
    private final UserRepository userRepository;

    public OrderController(OrderService orderService, UserRepository userRepository) {
        this.orderService = orderService;
        this.userRepository = userRepository;
    }

    @PostMapping
    public OrderResponse create(@RequestBody OrderRequest request, Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        log.info(
                "POST /api/orders userId={} addressId={} idempotencyKeyPresent={}",
                user.getId(),
                request.getAddressId(),
                request.getIdempotencyKey() != null && !request.getIdempotencyKey().isBlank());
        return orderService.createOrder(request, user);
    }

    @GetMapping
    public java.util.List<OrderResponse> getOrders(Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        return orderService.getOrdersByUser(user);
    }

    @GetMapping("/{orderId}")
    public OrderResponse getOrder(@PathVariable Long orderId, Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        return orderService.getOrderById(orderId, user);
    }

    @GetMapping("/{orderId}/tracking")
    public OrderTrackingResponse getTracking(@PathVariable Long orderId, Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        return orderService.getTrackingForUser(orderId, user);
    }

    @PatchMapping("/{orderId}/cancel")
    public void cancelOrder(@PathVariable Long orderId, Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        orderService.cancelOrder(orderId, user);
    }
}
