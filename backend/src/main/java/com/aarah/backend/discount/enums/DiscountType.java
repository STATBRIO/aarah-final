package com.aarah.backend.discount.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Discount value interpretation. JSON uses lowercase snake_case from frontend.
 */
public enum DiscountType {
    PERCENTAGE,
    FLAT,
    BUY_X_GET_Y,
    FREE_SHIPPING;

    @JsonCreator
    public static DiscountType fromApi(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String s = raw.trim().toLowerCase().replace('-', '_');
        return switch (s) {
            case "percentage" -> PERCENTAGE;
            case "fixed_amount" -> FLAT;
            case "buy_x_get_y" -> BUY_X_GET_Y;
            case "free_shipping" -> FREE_SHIPPING;
            default -> {
                String upper = raw.trim().toUpperCase().replace('-', '_');
                yield DiscountType.valueOf(upper);
            }
        };
    }

    @JsonValue
    public String toApi() {
        return switch (this) {
            case PERCENTAGE -> "percentage";
            case FLAT -> "fixed_amount";
            case BUY_X_GET_Y -> "buy_x_get_y";
            case FREE_SHIPPING -> "free_shipping";
        };
    }
}
