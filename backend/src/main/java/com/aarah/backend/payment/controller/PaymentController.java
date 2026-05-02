package com.aarah.backend.payment.controller;

import com.aarah.backend.payment.dto.PaymentCreateOrderRequest;
import com.aarah.backend.payment.dto.PaymentResponse;
import com.aarah.backend.payment.dto.PaymentVerifyRequest;
import com.aarah.backend.payment.service.PaymentService;
import com.aarah.backend.user.entity.User;
import com.aarah.backend.user.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * Mock payment gateway (Mejor Pay ready).
 */
@RestController
@RequestMapping("/api/payment")
public class PaymentController {

    private final PaymentService paymentService;
    private final UserRepository userRepository;

    public PaymentController(PaymentService paymentService, UserRepository userRepository) {
        this.paymentService = paymentService;
        this.userRepository = userRepository;
    }

    @PostMapping("/create-order")
    public PaymentResponse createOrder(@RequestBody PaymentCreateOrderRequest request,
                                       Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        return paymentService.createOrder(request, user);
    }

    @PostMapping("/verify")
    public PaymentResponse verify(@RequestBody PaymentVerifyRequest request) {
        return paymentService.verifyPayment(request);
    }
}
