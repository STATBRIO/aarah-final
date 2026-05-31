package com.aarah.backend.content.service.impl;

import com.aarah.backend.content.BannerPosition;
import com.aarah.backend.content.dto.*;
import com.aarah.backend.content.entity.Banner;
import com.aarah.backend.content.entity.InstagramPost;
import com.aarah.backend.content.entity.SiteSetting;
import com.aarah.backend.content.repository.BannerRepository;
import com.aarah.backend.content.repository.InstagramPostRepository;
import com.aarah.backend.content.repository.SiteSettingRepository;
import com.aarah.backend.content.service.ContentService;
import com.aarah.backend.exception.BadRequestException;
import com.aarah.backend.exception.ResourceNotFoundException;
import com.aarah.backend.upload.service.StorageService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * CMS-style content backed by PostgreSQL.
 */
@Service
public class ContentServiceImpl implements ContentService {

    /** Canonical stored form (matches admin UI {@code BannerPosition} keys). */
    private static final String DEFAULT_POSITION = "hero_main";

    private final BannerRepository bannerRepository;
    private final InstagramPostRepository instagramPostRepository;
    private final SiteSettingRepository siteSettingRepository;
    private final StorageService storageService;

    public ContentServiceImpl(BannerRepository bannerRepository,
                              InstagramPostRepository instagramPostRepository,
                              SiteSettingRepository siteSettingRepository,
                              StorageService storageService) {
        this.bannerRepository = bannerRepository;
        this.instagramPostRepository = instagramPostRepository;
        this.siteSettingRepository = siteSettingRepository;
        this.storageService = storageService;
    }

    @Override
    public List<BannerResponse> listBannersAdmin() {
        return bannerRepository.findAll().stream().map(this::toBanner).toList();
    }

    @Override
    @Transactional
    public BannerResponse createBanner(BannerRequest request) {
        String imageUrl = blankToNull(request.getImageUrl());
        String videoUrl = blankToNull(request.getVideoUrl());
        if (imageUrl == null && videoUrl == null) {
            throw new BadRequestException("Either imageUrl or videoUrl is required");
        }

        Banner b = new Banner();
        b.setImageUrl(imageUrl);
        b.setLinkUrl(request.getLinkUrl());
        b.setSortOrder(request.getSortOrder() != null ? request.getSortOrder() : 0);
        b.setActive(true);
        b.setTitle(request.getTitle());
        b.setSubtitle(request.getSubtitle());
        b.setButtonText(request.getButtonText());
        b.setVideoUrl(videoUrl);

        String pos = request.getPosition();
        if (pos == null || pos.isBlank()) {
            pos = DEFAULT_POSITION;
        } else {
            if (!isValidPosition(pos)) {
                throw new IllegalArgumentException("Invalid banner position");
            }
            pos = pos.toLowerCase();
        }
        b.setPosition(pos);

        return toBanner(bannerRepository.save(b));
    }

    @Override
    @Transactional
    public BannerResponse patchBanner(BannerPatchRequest request) {
        Banner b = bannerRepository.findById(request.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Banner not found"));
        if (request.getImageUrl() != null) {
            replaceManagedMedia(b.getImageUrl(), request.getImageUrl());
            b.setImageUrl(request.getImageUrl());
        }
        if (request.getLinkUrl() != null) {
            b.setLinkUrl(request.getLinkUrl());
        }
        if (request.getSortOrder() != null) {
            b.setSortOrder(request.getSortOrder());
        }
        if (request.getActive() != null) {
            b.setActive(request.getActive());
        }
        if (request.getTitle() != null) {
            b.setTitle(request.getTitle());
        }
        if (request.getSubtitle() != null) {
            b.setSubtitle(request.getSubtitle());
        }
        if (request.getButtonText() != null) {
            b.setButtonText(request.getButtonText());
        }
        if (request.getVideoUrl() != null) {
            replaceManagedMedia(b.getVideoUrl(), request.getVideoUrl());
            b.setVideoUrl(request.getVideoUrl());
        }
        if (request.getPosition() != null) {
            if (!isValidPosition(request.getPosition())) {
                throw new IllegalArgumentException("Invalid banner position");
            }
            b.setPosition(request.getPosition().toLowerCase());
        }
        return toBanner(bannerRepository.save(b));
    }

    @Override
    @Transactional
    public void deleteBanner(Long id) {
        Banner b = bannerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Banner not found"));
        b.setActive(false);
        bannerRepository.save(b);
    }

    @Override
    public List<BannerResponse> listBannersStorefront(String position) {
        try {
            if (position == null || position.isBlank()) {
                return bannerRepository.findByActiveIsTrueOrderBySortOrderAsc().stream()
                        .map(this::toBanner)
                        .toList();
            }
            String normalized = position.trim().toLowerCase();
            System.out.println("[ContentService] Fetching banners for position: " + normalized);
            if (!isValidPosition(normalized)) {
                System.out.println("[ContentService] Invalid position: " + normalized);
                return List.of();
            }
            List<Banner> banners = bannerRepository.findByActiveIsTrueAndPositionOrderBySortOrderAsc(normalized);
            System.out.println("[ContentService] Found " + banners.size() + " banners for " + normalized);
            return banners.stream()
                    .map(this::toBanner)
                    .toList();
        } catch (Exception e) {
            System.err.println("[ContentService] ERROR fetching banners for position: " + position);
            e.printStackTrace();
            throw e;
        }
    }

    @Override
    public List<InstagramResponse> listInstagramAdmin() {
        return instagramPostRepository.findAll().stream().map(this::toIg).toList();
    }

    @Override
    @Transactional
    public InstagramResponse createInstagram(InstagramRequest request) {
        InstagramPost p = new InstagramPost();
        p.setImageUrl(request.getImageUrl());
        p.setPermalink(request.getPermalink());
        p.setCaption(request.getCaption());
        p.setSortOrder(request.getSortOrder() != null ? request.getSortOrder() : 0);
        p.setActive(true);
        return toIg(instagramPostRepository.save(p));
    }

    @Override
    @Transactional
    public InstagramResponse patchInstagram(InstagramPatchRequest request) {
        InstagramPost p = instagramPostRepository.findById(request.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Instagram post not found"));
        if (request.getImageUrl() != null) {
            replaceManagedMedia(p.getImageUrl(), request.getImageUrl());
            p.setImageUrl(request.getImageUrl());
        }
        if (request.getPermalink() != null) {
            p.setPermalink(request.getPermalink());
        }
        if (request.getCaption() != null) {
            p.setCaption(request.getCaption());
        }
        if (request.getSortOrder() != null) {
            p.setSortOrder(request.getSortOrder());
        }
        if (request.getActive() != null) {
            p.setActive(request.getActive());
        }
        return toIg(instagramPostRepository.save(p));
    }

    @Override
    @Transactional
    public void deleteInstagram(Long id) {
        InstagramPost p = instagramPostRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Instagram post not found"));
        p.setActive(false);
        instagramPostRepository.save(p);
    }

    @Override
    public List<InstagramResponse> listInstagramStorefront() {
        return instagramPostRepository.findByActiveIsTrueOrderBySortOrderAsc().stream()
                .map(this::toIg)
                .toList();
    }

    @Override
    @Transactional
    public SiteSettingsMapResponse getSettingsStorefront() {
        return new SiteSettingsMapResponse(ensureAndLoadSettings());
    }

    @Override
    @Transactional
    public SiteSettingsMapResponse getSettingsAdmin() {
        return new SiteSettingsMapResponse(ensureAndLoadSettings());
    }

    @Override
    @Transactional
    public void patchSettings(Map<String, String> partial) {
        for (Map.Entry<String, String> e : partial.entrySet()) {
            SiteSetting s = siteSettingRepository.findBySettingKey(e.getKey())
                    .orElseGet(SiteSetting::new);
            if (s.getId() == null) {
                s.setSettingKey(e.getKey());
            }
            s.setSettingValue(e.getValue());
            siteSettingRepository.save(s);
        }
    }

    private Map<String, String> ensureAndLoadSettings() {
        Map<String, String> current = loadAllSettingsMap();
        
        // Define critical defaults
        Map<String, String> defaults = new HashMap<>();
        defaults.put("storeName", "AARAH");
        defaults.put("email", "support@aarah.in");
        defaults.put("phone", "+91 99999 88888");
        defaults.put("address", "Aarah Boutique, MG Road, Bangalore, India");
        defaults.put("currency", "INR");
        defaults.put("instagramUrl", "https://instagram.com/aarah");
        defaults.put("instagramHandle", "@aarah");
        defaults.put("facebook", "https://facebook.com/aarah");
        defaults.put("youtube", "https://youtube.com/@aarah");
        
        defaults.put("storyKicker", "OUR STORY");
        defaults.put("storyTitle", "Made for every stage of motherhood.");
        defaults.put("storyDescription", "At Aarah, we believe every mother deserves to feel beautiful, comfortable, and confident.");
        
        boolean updated = false;
        for (Map.Entry<String, String> entry : defaults.entrySet()) {
            if (!current.containsKey(entry.getKey())) {
                SiteSetting s = new SiteSetting();
                s.setSettingKey(entry.getKey());
                s.setSettingValue(entry.getValue());
                siteSettingRepository.save(s);
                current.put(entry.getKey(), entry.getValue());
                updated = true;
            }
        }
        
        return current;
    }

    private Map<String, String> loadAllSettingsMap() {
        return siteSettingRepository.findAll().stream()
                .collect(Collectors.toMap(SiteSetting::getSettingKey, SiteSetting::getSettingValue,
                        (a, b) -> b, HashMap::new));
    }

    private static String blankToNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private boolean isValidPosition(String position) {
        if (position == null) {
            return false;
        }
        try {
            BannerPosition.valueOf(position.toUpperCase());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private BannerResponse toBanner(Banner b) {
        return new BannerResponse(
                b.getId(),
                b.getTitle(),
                b.getSubtitle(),
                b.getButtonText(),
                b.getImageUrl(),
                b.getVideoUrl(),
                b.getPosition(),
                b.getSortOrder(),
                b.getLinkUrl(),
                b.isActive(),
                b.getCreatedAt(),
                b.getUpdatedAt()
        );
    }

    private InstagramResponse toIg(InstagramPost p) {
        return new InstagramResponse(p.getId(), p.getImageUrl(), p.getPermalink(), p.getCaption(),
                p.getSortOrder(), p.isActive());
    }

    private void replaceManagedMedia(String previousUrl, String nextUrl) {
        if (previousUrl == null || previousUrl.isBlank() || java.util.Objects.equals(previousUrl, nextUrl)) {
            return;
        }
        storageService.deleteIfManaged(previousUrl);
    }
}
