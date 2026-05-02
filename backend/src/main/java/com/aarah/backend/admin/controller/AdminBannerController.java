package com.aarah.backend.admin.controller;

import com.aarah.backend.content.dto.BannerPatchRequest;
import com.aarah.backend.content.dto.BannerRequest;
import com.aarah.backend.content.dto.BannerResponse;
import com.aarah.backend.content.service.ContentService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Banner management.
 */
@RestController
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
@RequestMapping("/api/admin/banners")
public class AdminBannerController {

    private final ContentService contentService;

    public AdminBannerController(ContentService contentService) {
        this.contentService = contentService;
    }

    @GetMapping
    public List<BannerResponse> list() {
        return contentService.listBannersAdmin();
    }

    @PostMapping
    public BannerResponse create(@Valid @RequestBody BannerRequest request) {
        return contentService.createBanner(request);
    }

    @PatchMapping
    public BannerResponse patch(@Valid @RequestBody BannerPatchRequest request) {
        return contentService.patchBanner(request);
    }

    @PatchMapping("/{id}")
    public BannerResponse patchById(@PathVariable Long id, @RequestBody BannerPatchRequest request) {
        request.setId(id);
        return contentService.patchBanner(request);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        contentService.deleteBanner(id);
    }
}
