package com.aarah.backend.media.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Storefront media delivery tuning (cache headers, etc.).
 */
@ConfigurationProperties(prefix = "app.media")
public class MediaProperties {

    private String cacheControl = "public, max-age=86400";
    private String immutableCacheControl = "public, max-age=31536000, immutable";

    public String getCacheControl() {
        return cacheControl;
    }

    public void setCacheControl(String cacheControl) {
        this.cacheControl = cacheControl;
    }

    public String getImmutableCacheControl() {
        return immutableCacheControl;
    }

    public void setImmutableCacheControl(String immutableCacheControl) {
        this.immutableCacheControl = immutableCacheControl;
    }
}
