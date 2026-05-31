package com.aarah.backend.user.controller;

import com.aarah.backend.order.dto.OrderResponse;
import com.aarah.backend.order.service.OrderService;
import com.aarah.backend.user.entity.User;
import com.aarah.backend.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * Authenticated customer order history and cancellation.
 */
@RestController
@RequestMapping("/api/user/orders")
public class UserOrderController {

    private final OrderService orderService;
    private final UserRepository userRepository;

    public UserOrderController(OrderService orderService, UserRepository userRepository) {
        this.orderService = orderService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public Page<OrderResponse> list(@RequestParam(required = false) Long customerId,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "20") int pageSize,
                                    @RequestParam(defaultValue = "false") boolean includeIncomplete,
                                    Authentication authentication) {
        User u = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        return orderService.getUserOrders(customerId, u, PageRequest.of(page, pageSize), includeIncomplete);
    }

    @PostMapping("/{id}/cancel")
    public OrderResponse cancel(@PathVariable Long id, Authentication authentication) {
        User u = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        return orderService.cancelOrderById(id, u.getId());
    }
}
