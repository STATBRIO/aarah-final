package com.aarah.backend.order.service;

import com.aarah.backend.cart.entity.CartItem;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;

/**
 * Stable hash of cart + checkout context for duplicate-order prevention.
 */
@Component
public class OrderCartFingerprintService {

    public String fingerprint(List<CartItem> cartItems, Long addressId, String discountCode) {
        StringBuilder sb = new StringBuilder();
        sb.append("addr:").append(addressId == null ? 0 : addressId).append('|');
        sb.append("coupon:").append(normalizeCoupon(discountCode)).append('|');
        cartItems.stream()
                .sorted(Comparator.comparing(ci -> ci.getProductSize().getId()))
                .forEach(ci -> sb.append(ci.getProductSize().getId())
                        .append(':')
                        .append(ci.getQuantity())
                        .append(';'));
        return sha256Hex(sb.toString());
    }

    private static String normalizeCoupon(String discountCode) {
        if (discountCode == null || discountCode.isBlank()) {
            return "";
        }
        return discountCode.trim().toUpperCase(Locale.ROOT);
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
