package com.aarah.backend.discount.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum AppliesTo {
    ALL,
    SPECIFIC_CATEGORIES,
    SPECIFIC_PRODUCTS;

    @JsonCreator
    public static AppliesTo fromApi(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String s = raw.trim().toLowerCase().replace('-', '_');
        return switch (s) {
            case "all" -> ALL;
            case "specific_categories" -> SPECIFIC_CATEGORIES;
            case "specific_products" -> SPECIFIC_PRODUCTS;
            default -> {
                String upper = raw.trim().toUpperCase().replace('-', '_');
                yield AppliesTo.valueOf(upper);
            }
        };
    }

    @JsonValue
    public String toApi() {
        return switch (this) {
            case ALL -> "all";
            case SPECIFIC_CATEGORIES -> "specific_categories";
            case SPECIFIC_PRODUCTS -> "specific_products";
        };
    }
}
