package com.aarah.backend.admin.controller;

import com.aarah.backend.exception.BadRequestException;
import com.aarah.backend.media.service.AdminMediaUrlService;
import com.aarah.backend.upload.config.StorageProperties;
import com.aarah.backend.upload.dto.AdminUploadResponse;
import com.aarah.backend.upload.model.StoredObject;
import com.aarah.backend.upload.service.StorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Admin multipart upload to configured object storage (local disk or S3-compatible).
 */
@RestController
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
@RequestMapping("/api/admin/upload")
public class AdminUploadController {

    private static final Logger log = LoggerFactory.getLogger(AdminUploadController.class);

    private final StorageService storageService;
    private final StorageProperties storageProperties;
    private final AdminMediaUrlService adminMediaUrlService;

    public AdminUploadController(StorageService storageService,
                                 StorageProperties storageProperties,
                                 AdminMediaUrlService adminMediaUrlService) {
        this.storageService = storageService;
        this.storageProperties = storageProperties;
        this.adminMediaUrlService = adminMediaUrlService;
    }

    @PostMapping
    public ResponseEntity<AdminUploadResponse> upload(
            @RequestParam(value = "file", required = false) MultipartFile file,
            @RequestParam(value = "context", required = false, defaultValue = "general") String context) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("File is required");
        }
        StoredObject stored = storageService.store(file, context);
        String storageKey = stored.storageKey();
        String mediaUrl = adminMediaUrlService.previewMediaUrl(storageKey);
        log.info("[STORAGE UPLOAD] endpoint=/api/admin/upload provider={} implementation={} context={} storageKey={} mediaUrl={}",
                storageProperties.getProvider(),
                storageService.getClass().getSimpleName(),
                context,
                storageKey,
                mediaUrl);
        return ResponseEntity.ok(new AdminUploadResponse(true, storageKey, mediaUrl, mediaUrl));
    }
}
