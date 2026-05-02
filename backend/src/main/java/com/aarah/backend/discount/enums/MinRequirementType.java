package com.aarah.backend.discount.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum MinRequirementType {
    NONE,
    MIN_AMOUNT,
    MIN_QUANTITY;

    @JsonCreator
    public static MinRequirementType fromApi(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String s = raw.trim().toLowerCase().replace('-', '_');
        return switch (s) {
            case "none" -> NONE;
            case "min_amount" -> MIN_AMOUNT;
            case "min_quantity" -> MIN_QUANTITY;
            default -> {
                String upper = raw.trim().toUpperCase().replace('-', '_');
                yield MinRequirementType.valueOf(upper);
            }
        };
    }

    @JsonValue
    public String toApi() {
        return switch (this) {
            case NONE -> "none";
            case MIN_AMOUNT -> "min_amount";
            case MIN_QUANTITY -> "min_quantity";
        };
    }
}
