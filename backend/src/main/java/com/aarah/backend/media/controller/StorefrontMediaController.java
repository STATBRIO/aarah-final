package com.aarah.backend.media.controller;

import com.aarah.backend.common.api.SkipApiResponseWrapper;
import com.aarah.backend.media.service.MediaDeliveryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public storefront media proxy — streams private object storage without exposing credentials.
 */
@RestController
@SkipApiResponseWrapper
@RequestMapping("/api/storefront/media")
public class StorefrontMediaController {

    private final MediaDeliveryService mediaDeliveryService;

    public StorefrontMediaController(MediaDeliveryService mediaDeliveryService) {
        this.mediaDeliveryService = mediaDeliveryService;
    }

    @GetMapping("/products/{imageId}")
    public ResponseEntity<?> getProductImage(
            @PathVariable Long imageId,
            @RequestHeader(value = "If-None-Match", required = false) String ifNoneMatch) {
        return mediaDeliveryService.deliverProductImage(imageId, ifNoneMatch);
    }
}
