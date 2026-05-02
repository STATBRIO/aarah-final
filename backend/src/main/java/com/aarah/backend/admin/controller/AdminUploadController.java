package com.aarah.backend.admin.controller;

import com.aarah.backend.exception.BadRequestException;
import com.aarah.backend.upload.dto.AdminUploadResponse;
import com.aarah.backend.upload.service.ObjectStorageService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Admin multipart upload to local {@code /uploads} storage.
 */
@RestController
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
@RequestMapping("/api/admin/upload")
public class AdminUploadController {

    private final ObjectStorageService objectStorageService;

    public AdminUploadController(ObjectStorageService objectStorageService) {
        this.objectStorageService = objectStorageService;
    }

    @PostMapping
    public ResponseEntity<AdminUploadResponse> upload(@RequestParam(value = "file", required = false) MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("File is required");
        }
        String url = objectStorageService.storeAndPublicUrl(file);
        return ResponseEntity.ok(new AdminUploadResponse(true, url));
    }
}
