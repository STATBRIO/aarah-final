package com.aarah.backend.media.controller;

import com.aarah.backend.common.api.SkipApiResponseWrapper;
import com.aarah.backend.exception.BadRequestException;
import com.aarah.backend.media.service.AdminMediaPreviewService;
import com.aarah.backend.media.service.MediaDeliveryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Admin-only media preview by storage key (signed URL — no JWT required on {@code <img>} tags).
 */
@RestController
@RequestMapping("/api/admin/media")
public class AdminMediaController {

    private final MediaDeliveryService mediaDeliveryService;
    private final AdminMediaPreviewService adminMediaPreviewService;

    public AdminMediaController(MediaDeliveryService mediaDeliveryService,
                                AdminMediaPreviewService adminMediaPreviewService) {
        this.mediaDeliveryService = mediaDeliveryService;
        this.adminMediaPreviewService = adminMediaPreviewService;
    }

    @SkipApiResponseWrapper
    @GetMapping("/preview")
    public ResponseEntity<?> preview(
            @RequestParam("key") String storageKey,
            @RequestParam("exp") long expiresAt,
            @RequestParam("sig") String signature,
            @RequestHeader(value = "If-None-Match", required = false) String ifNoneMatch) {
        if (!adminMediaPreviewService.isValidPreviewRequest(storageKey, expiresAt, signature)) {
            throw new BadRequestException("Invalid or expired media preview URL");
        }
        return mediaDeliveryService.deliverStorageReference(storageKey, ifNoneMatch);
    }

    @GetMapping("/preview-url")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<AdminMediaPreviewUrlResponse> previewUrl(@RequestParam("key") String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            throw new BadRequestException("key is required");
        }
        String mediaUrl = adminMediaPreviewService.previewPath(storageKey.trim());
        if (mediaUrl == null) {
            throw new BadRequestException("Unable to build preview URL");
        }
        return ResponseEntity.ok(new AdminMediaPreviewUrlResponse(storageKey.trim(), mediaUrl));
    }
}
