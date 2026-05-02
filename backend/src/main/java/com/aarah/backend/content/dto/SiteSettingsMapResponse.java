package com.aarah.backend.content.dto;

import java.util.Map;

/**
 * Key-value settings for storefront.
 */
public class SiteSettingsMapResponse {

    private Map<String, String> settings;

    public SiteSettingsMapResponse(Map<String, String> settings) {
        this.settings = settings;
    }

    public Map<String, String> getSettings() {
        return settings;
    }
}
