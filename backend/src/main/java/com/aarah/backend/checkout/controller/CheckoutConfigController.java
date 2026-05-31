package com.aarah.backend.checkout.controller;

import com.aarah.backend.checkout.config.CheckoutProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/checkout")
public class CheckoutConfigController {

    private final CheckoutProperties checkoutProperties;

    public CheckoutConfigController(CheckoutProperties checkoutProperties) {
        this.checkoutProperties = checkoutProperties;
    }

    @GetMapping("/config")
    public Map<String, Object> config() {
        return Map.of(
                "useCheckoutSessions", checkoutProperties.isUseCheckoutSessions(),
                "idempotencyWindowMinutes", checkoutProperties.getIdempotencyWindowMinutes());
    }
}
