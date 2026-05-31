package com.aarah.backend.checkout.controller;

import com.aarah.backend.checkout.dto.CheckoutSessionRequest;
import com.aarah.backend.checkout.dto.CheckoutSessionResponse;
import com.aarah.backend.checkout.service.CheckoutSessionService;
import com.aarah.backend.user.entity.User;
import com.aarah.backend.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/checkout")
public class CheckoutSessionController {

    private static final Logger log = LoggerFactory.getLogger(CheckoutSessionController.class);

    private final CheckoutSessionService checkoutSessionService;
    private final UserRepository userRepository;

    public CheckoutSessionController(CheckoutSessionService checkoutSessionService,
                                       UserRepository userRepository) {
        this.checkoutSessionService = checkoutSessionService;
        this.userRepository = userRepository;
    }

    @PostMapping("/sessions")
    public CheckoutSessionResponse createSession(@RequestBody CheckoutSessionRequest request,
                                                 Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        log.info("POST /api/checkout/sessions userId={}", user.getId());
        return checkoutSessionService.createSession(request, user);
    }
}
