package com.aarah.backend.admin.controller;

import com.aarah.backend.content.dto.InstagramPatchRequest;
import com.aarah.backend.content.dto.InstagramRequest;
import com.aarah.backend.content.dto.InstagramResponse;
import com.aarah.backend.content.service.ContentService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Instagram tiles management.
 */
@RestController
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
@RequestMapping("/api/admin/instagram")
public class AdminInstagramController {

    private final ContentService contentService;

    public AdminInstagramController(ContentService contentService) {
        this.contentService = contentService;
    }

    @GetMapping
    public List<InstagramResponse> list() {
        return contentService.listInstagramAdmin();
    }

    @PostMapping
    public InstagramResponse create(@Valid @RequestBody InstagramRequest request) {
        return contentService.createInstagram(request);
    }

    @PatchMapping
    public InstagramResponse patch(@Valid @RequestBody InstagramPatchRequest request) {
        return contentService.patchInstagram(request);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        contentService.deleteInstagram(id);
    }
}
