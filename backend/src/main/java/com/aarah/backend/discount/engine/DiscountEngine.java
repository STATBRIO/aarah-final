package com.aarah.backend.discount.engine;

import com.aarah.backend.discount.dto.DiscountCartLineDto;
import com.aarah.backend.discount.entity.Discount;
import com.aarah.backend.user.entity.User;

import java.math.BigDecimal;
import java.util.List;

/**
 * Reusable discount evaluation and redemption — use from storefront validate and order checkout.
 */
public interface DiscountEngine {

    /**
     * Resolves category ids and builds normalized lines (ignores null/empty input).
     */
    List<DiscountCartLine> normalizeLines(List<DiscountCartLineDto> dtos);

    /**
     * Load active discount by code (no lock) and evaluate — for preview/validate APIs.
     */
    DiscountApplicationResult evaluatePreview(String code, List<DiscountCartLine> lines,
                                              BigDecimal cartSubtotalOrNull, Long userId);

    /**
     * Evaluate against an already-loaded discount row (e.g. locked for checkout).
     */
    DiscountApplicationResult evaluateLoaded(Discount d, List<DiscountCartLine> lines,
                                             BigDecimal cartSubtotal, Long userId);

    /**
     * Persist global and per-customer usage after a successful order. Call within the same transaction as order commit.
     */
    void recordSuccessfulRedemption(Discount discount, User user);
}
