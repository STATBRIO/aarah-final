package com.aarah.backend.payment.controller;

import com.aarah.backend.payment.dto.PaymentCreateOrderRequest;
import com.aarah.backend.payment.dto.PaymentResponse;
import com.aarah.backend.payment.dto.PaymentSetupDiagnosticsResponse;
import com.aarah.backend.payment.dto.PaymentReturnForensicsRequest;
import com.aarah.backend.payment.dto.PaymentReturnForensicsResponse;
import com.aarah.backend.payment.dto.PaymentVerifyRequest;
import com.aarah.backend.payment.service.PaymentService;
import com.aarah.backend.user.entity.User;
import com.aarah.backend.user.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * Storefront payment: PayGlocal initiate (Phase 1) and legacy verify endpoint.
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

    @GetMapping("/setup-diagnostics")
    public PaymentSetupDiagnosticsResponse setupDiagnostics(Authentication authentication) {
        userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        return paymentService.getSetupDiagnostics();
    }

    @GetMapping("/status")
    public PaymentResponse status(@RequestParam String reference, Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        return paymentService.getPaymentStatus(reference, user);
    }

    @PostMapping("/reconcile")
    public PaymentResponse reconcile(@RequestParam String reference, Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        return paymentService.reconcilePayment(reference, user);
    }

    /**
     * Captures browser return query params and runs immediate Status API verification (diagnostics).
     */
    @PostMapping("/return-forensics")
    public PaymentReturnForensicsResponse returnForensics(@RequestBody PaymentReturnForensicsRequest request,
                                                          Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        return paymentService.recordReturnForensics(request, user);
    }

    @PostMapping("/verify")
    public PaymentResponse verify(@RequestBody PaymentVerifyRequest request, Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        return paymentService.verifyPayment(request, user);
    }
}
