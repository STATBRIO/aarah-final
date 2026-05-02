package com.aarah.backend.content;

/**
 * Allowed banner placement keys (validated only; persisted as {@link String} on {@link com.aarah.backend.content.entity.Banner}).
 * Names match the uppercase form of the admin UI / storefront keys (e.g. {@code hero_main} → {@code HERO_MAIN}).
 */
public enum BannerPosition {
    HERO_MAIN,
    NEW_ARRIVALS,
    BEST_SELLERS,
    MAMA_STORY,
    JOURNEY_BANNER,
    PROMO_BENTO,
    FEATURE_BLOCKS,
    FOOTER_PROMO,
    ABOUT_SECTION,
    CONTACT_SECTION,
    STORY_VIDEO
}
