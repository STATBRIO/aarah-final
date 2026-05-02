package com.aarah.backend.storefront.controller;

import com.aarah.backend.storefront.dto.NewsletterSubscribeRequest;
import com.aarah.backend.storefront.service.NewsletterService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/**
 * Newsletter subscription endpoint.
 */
@RestController
@RequestMapping("/api/storefront/newsletter")
public class StorefrontNewsletterController {

    private final NewsletterService newsletterService;

    public StorefrontNewsletterController(NewsletterService newsletterService) {
        this.newsletterService = newsletterService;
    }

    /**
     * Subscribes email to newsletter list.
     *
     * @param request subscription request
     */
    @PostMapping("/subscribe")
    public void subscribe(@Valid @RequestBody NewsletterSubscribeRequest request) {
        newsletterService.subscribe(request.getEmail());
    }
}
