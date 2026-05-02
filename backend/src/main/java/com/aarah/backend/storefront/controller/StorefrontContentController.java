package com.aarah.backend.storefront.controller;

import com.aarah.backend.content.dto.BannerResponse;
import com.aarah.backend.content.dto.InstagramResponse;
import com.aarah.backend.content.dto.SiteSettingsMapResponse;
import com.aarah.backend.content.service.ContentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Public CMS slices.
 */
@RestController
@RequestMapping("/api/storefront")
public class StorefrontContentController {

    private final ContentService contentService;

    public StorefrontContentController(ContentService contentService) {
        this.contentService = contentService;
    }

    @GetMapping("/banners")
    public List<BannerResponse> banners(@RequestParam(required = false) String position) {
        return contentService.listBannersStorefront(position);
    }

    @GetMapping("/instagram")
    public List<InstagramResponse> instagram() {
        return contentService.listInstagramStorefront();
    }

    @GetMapping("/settings")
    public SiteSettingsMapResponse settings() {
        return contentService.getSettingsStorefront();
    }
}
