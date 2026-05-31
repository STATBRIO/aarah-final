package com.aarah.backend.discount.engine.impl;

import com.aarah.backend.discount.dto.DiscountCartLineDto;
import com.aarah.backend.discount.engine.DiscountApplicationResult;
import com.aarah.backend.discount.engine.DiscountCartLine;
import com.aarah.backend.discount.engine.DiscountEngine;
import com.aarah.backend.discount.entity.Discount;
import com.aarah.backend.discount.entity.DiscountCustomerUsage;
import com.aarah.backend.discount.metrics.DiscountObservation;
import com.aarah.backend.discount.enums.AppliesTo;
import com.aarah.backend.discount.enums.DiscountType;
import com.aarah.backend.discount.enums.MinRequirementType;
import com.aarah.backend.discount.repository.DiscountRepository;
import com.aarah.backend.discount.service.DiscountPerUserLimitService;
import com.aarah.backend.product.entity.Product;
import com.aarah.backend.product.repository.ProductRepository;
import com.aarah.backend.user.entity.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Central place for discount math, caps, and usage rules.
 */
@Service
public class DiscountEngineImpl implements DiscountEngine {

    private static final Logger log = LoggerFactory.getLogger(DiscountEngineImpl.class);

    private static final RoundingMode RM = RoundingMode.HALF_UP;
    private static final int SCALE = 2;

    private final DiscountRepository discountRepository;
    private final ProductRepository productRepository;
    private final DiscountObservation observation;
    private final DiscountPerUserLimitService perUserLimitService;

    public DiscountEngineImpl(DiscountRepository discountRepository,
                              ProductRepository productRepository,
                              DiscountObservation observation,
                              DiscountPerUserLimitService perUserLimitService) {
        this.discountRepository = discountRepository;
        this.productRepository = productRepository;
        this.observation = observation;
        this.perUserLimitService = perUserLimitService;
    }

    @Override
    public List<DiscountCartLine> normalizeLines(List<DiscountCartLineDto> dtos) {
        if (dtos == null || dtos.isEmpty()) {
            return List.of();
        }
        List<DiscountCartLine> out = new ArrayList<>();
        for (DiscountCartLineDto dto : dtos) {
            if (dto.getProductId() == null || dto.getQuantity() == null || dto.getLineSubtotal() == null) {
                continue;
            }
            Long categoryId = dto.getCategoryId();
            if (categoryId == null) {
                categoryId = productRepository.findById(dto.getProductId())
                        .map(Product::getCategory)
                        .map(c -> c != null ? c.getId() : null)
                        .orElse(null);
            }
            out.add(new DiscountCartLine(
                    dto.getProductId(),
                    categoryId,
                    dto.getQuantity(),
                    dto.getLineSubtotal()
            ));
        }
        return out;
    }

    @Override
    @Transactional(readOnly = true)
    public DiscountApplicationResult evaluatePreview(String code, List<DiscountCartLine> lines,
                                                     BigDecimal cartSubtotalOrNull, Long userId) {
        if (code == null || code.isBlank()) {
            return DiscountApplicationResult.invalid("Code is required", safe(cartSubtotalOrNull));
        }
        return discountRepository.findByCodeIgnoreCaseAndActiveIsTrue(code.trim())
                .map(d -> evaluateLoaded(d, lines, cartSubtotalOrNull, userId))
                .orElseGet(() -> {
                    observation.recordDiscountRejected("invalid_or_inactive_code");
                    return DiscountApplicationResult.invalid("Invalid coupon", safe(cartSubtotalOrNull));
                });
    }

    @Override
    @Transactional(readOnly = true)
    public DiscountApplicationResult evaluateLoaded(Discount d, List<DiscountCartLine> lines,
                                                    BigDecimal cartSubtotalOrNull, Long userId) {
        List<DiscountCartLine> safeLines = lines != null ? lines : List.of();

        BigDecimal cartSubtotal = resolveCartSubtotal(safeLines, cartSubtotalOrNull);
        if (cartSubtotal.compareTo(BigDecimal.ZERO) < 0) {
            log.warn("Rejecting coupon id={} code={}: negative cartSubtotal", d.getId(), d.getCode());
            observation.recordDiscountRejected("negative_cart_subtotal", typeTag(d));
            return DiscountApplicationResult.invalid("Invalid cart subtotal", BigDecimal.ZERO);
        }

        DiscountApplicationResult badConfig = validatePersistedCouponConfiguration(d, cartSubtotal);
        if (badConfig != null) {
            return badConfig;
        }

        LocalDateTime now = LocalDateTime.now();
        if (d.getExpiresAt() != null && d.getExpiresAt().isBefore(now)) {
            return DiscountApplicationResult.invalid("Coupon expired", cartSubtotal);
        }
        if (d.getStartDate() != null && d.getStartDate().isAfter(now)) {
            return DiscountApplicationResult.invalid("Coupon not yet active", cartSubtotal);
        }
        if (!withinGlobalUsageLimit(d)) {
            log.warn("Coupon usage limit reached at preview id={} code={}", d.getId(), d.getCode());
            observation.recordDiscountRejected("preview_usage_limit", typeTag(d));
            return DiscountApplicationResult.invalid("Coupon usage limit reached", cartSubtotal);
        }
        if (Boolean.TRUE.equals(d.getOncePerCustomer()) || perUserLimitService.effectivePerUserLimit(d) != null) {
            if (userId == null) {
                return DiscountApplicationResult.invalid("Sign in to use this coupon", cartSubtotal);
            }
            if (perUserLimitService.hasCustomerReachedLimit(d, userId)) {
                return DiscountApplicationResult.invalid("You have already used this coupon", cartSubtotal);
            }
        }

        if (requiresLineItems(d) && safeLines.isEmpty()) {
            log.debug("Coupon id={} requires line items; cart lines empty", d.getId());
            return DiscountApplicationResult.invalid("Add cart line details to use this coupon", cartSubtotal);
        }

        MinRequirementType mrt = effectiveMinRequirementType(d);
        if (mrt == MinRequirementType.MIN_AMOUNT) {
            BigDecimal min = effectiveMinRequirementValue(d);
            if (min == null) {
                observation.recordDiscountRejected("min_amount_value_missing_at_runtime", typeTag(d));
                return DiscountApplicationResult.invalid("Invalid coupon configuration", cartSubtotal);
            }
            if (cartSubtotal.compareTo(min) < 0) {
                observation.recordDiscountRejected("min_cart_not_met", typeTag(d));
                return DiscountApplicationResult.invalid("Minimum cart value not met", cartSubtotal);
            }
        }

        List<DiscountCartLine> eligible = filterEligible(d, safeLines);
        if (scopeRequiresEligibility(d) && eligible.isEmpty()) {
            return DiscountApplicationResult.invalid("No eligible items in cart for this coupon", cartSubtotal);
        }

        if (mrt == MinRequirementType.MIN_QUANTITY) {
            int eligibleQty = sumQuantity(eligible);
            BigDecimal need = d.getMinRequirementValue();
            if (need == null) {
                return DiscountApplicationResult.invalid("Invalid coupon configuration", cartSubtotal);
            }
            if (new BigDecimal(eligibleQty).compareTo(need) < 0) {
                return DiscountApplicationResult.invalid("Minimum item quantity not met", cartSubtotal);
            }
        }

        if (d.getType() == DiscountType.BUY_X_GET_Y) {
            int eligibleQty = sumQuantity(eligible);
            int buyX = d.getBuyQuantity();
            int getY = d.getValue() != null ? d.getValue().intValue() : 0;
            int bundleSize = buyX + getY;
            if (eligibleQty < bundleSize) {
                observation.recordDiscountRejected("buy_x_get_y_insufficient_qty", typeTag(d));
                return DiscountApplicationResult.invalid("Required product quantity not met", cartSubtotal);
            }
            int completeSets = eligibleQty / bundleSize;
            log.info("BUY_X_GET_Y coupon id={} code={} eligibleQty={} buyX={} getY={} completeSets={}",
                    d.getId(), d.getCode(), eligibleQty, buyX, getY, completeSets);
        }

        AppliesTo applies = effectiveAppliesTo(d);
        BigDecimal eligibleSubtotal = eligibleLinesSubtotal(safeLines, eligible, applies, cartSubtotal);

        return computeAmounts(d, cartSubtotal, eligibleSubtotal, eligible);
    }

    @Override
    @Transactional
    public void recordSuccessfulRedemption(Discount discount, User user) {
        log.warn("recordSuccessfulRedemption ignored — usage is recorded once per order after payment success. discountId={} code={}",
                discount.getId(), discount.getCode());
        observation.recordDiscountRejected("legacy_redemption_api_no_order_context", typeTag(discount));
    }

    /**
     * Validates DB-backed rules so misconfigured coupons fail closed at runtime.
     */
    private DiscountApplicationResult validatePersistedCouponConfiguration(Discount d, BigDecimal cartSubtotal) {
        AppliesTo applies = effectiveAppliesTo(d);
        if (applies == AppliesTo.SPECIFIC_CATEGORIES) {
            if (d.getSelectedCategoryIds() == null || d.getSelectedCategoryIds().isEmpty()) {
                log.warn("Invalid coupon config: SPECIFIC_CATEGORIES with empty ids id={}", d.getId());
                observation.recordDiscountRejected("scoped_categories_empty", typeTag(d));
                return DiscountApplicationResult.invalid("Invalid coupon configuration", cartSubtotal);
            }
        }
        if (applies == AppliesTo.SPECIFIC_PRODUCTS) {
            if (d.getSelectedProductIds() == null || d.getSelectedProductIds().isEmpty()) {
                log.warn("Invalid coupon config: SPECIFIC_PRODUCTS with empty ids id={}", d.getId());
                observation.recordDiscountRejected("scoped_products_empty", typeTag(d));
                return DiscountApplicationResult.invalid("Invalid coupon configuration", cartSubtotal);
            }
        }
        if (d.getType() == DiscountType.BUY_X_GET_Y) {
            if (d.getBuyQuantity() == null || d.getBuyQuantity() <= 0) {
                log.warn("Invalid coupon config: BUY_X_GET_Y buyQuantity id={}", d.getId());
                observation.recordDiscountRejected("buy_x_get_y_bad_buy_quantity", typeTag(d));
                return DiscountApplicationResult.invalid("Invalid coupon configuration", cartSubtotal);
            }
        }
        MinRequirementType mrt = effectiveMinRequirementType(d);
        if (mrt == MinRequirementType.MIN_AMOUNT && effectiveMinRequirementValue(d) == null) {
            log.warn("Invalid coupon config: MIN_AMOUNT without value id={}", d.getId());
            observation.recordDiscountRejected("min_amount_missing_value_config", typeTag(d));
            return DiscountApplicationResult.invalid("Invalid coupon configuration", cartSubtotal);
        }
        return null;
    }

    private DiscountApplicationResult computeAmounts(Discount d, BigDecimal cartSubtotal,
                                                   BigDecimal eligibleSubtotal,
                                                   List<DiscountCartLine> eligibleLines) {
        BigDecimal capBase = eligibleSubtotal.max(BigDecimal.ZERO);

        DiscountType type = d.getType();
        if (type == DiscountType.FREE_SHIPPING) {
            BigDecimal finalMerch = cartSubtotal.setScale(SCALE, RM);
            log.info("Coupon evaluation ok code={} orderId=n/a discountId={} type={} merchandiseDiscount=0 freeShipping=true cartSubtotalBefore={} cartSubtotalAfter={}",
                    d.getCode(), d.getId(), type, cartSubtotal, finalMerch);
            return new DiscountApplicationResult(true, "OK", d.getId(),
                    BigDecimal.ZERO.setScale(SCALE, RM), true, cartSubtotal, finalMerch,
                    d.getDerivedDescription(), d.getDerivedTerms());
        }

        BigDecimal discount;
        switch (type) {
            case PERCENTAGE -> {
                BigDecimal raw = capBase.multiply(d.getValue())
                        .divide(BigDecimal.valueOf(100), SCALE + 4, RM);
                discount = raw.max(BigDecimal.ZERO).min(capBase).setScale(SCALE, RM);
            }
            case FLAT -> discount = d.getValue().max(BigDecimal.ZERO).min(capBase).setScale(SCALE, RM);
            case BUY_X_GET_Y -> discount = computeBuyXGetYMerchandiseDiscount(d, eligibleLines, capBase);
            default -> discount = BigDecimal.ZERO.setScale(SCALE, RM);
        }

        discount = discount.min(capBase).min(cartSubtotal).max(BigDecimal.ZERO).setScale(SCALE, RM);

        BigDecimal finalSubtotal = cartSubtotal.subtract(discount).setScale(SCALE, RM);
        if (finalSubtotal.compareTo(BigDecimal.ZERO) < 0) {
            finalSubtotal = BigDecimal.ZERO.setScale(SCALE, RM);
            discount = cartSubtotal.setScale(SCALE, RM);
        }

        if (discount.compareTo(capBase) > 0) {
            discount = capBase.min(cartSubtotal).setScale(SCALE, RM);
            finalSubtotal = cartSubtotal.subtract(discount).setScale(SCALE, RM);
        }

        log.info("Coupon evaluation ok code={} orderId=n/a discountId={} type={} merchandiseDiscount={} freeShipping=false cartSubtotalBefore={} cartSubtotalAfter={}",
                d.getCode(), d.getId(), type, discount, cartSubtotal, finalSubtotal);

        return new DiscountApplicationResult(true, "OK", d.getId(), discount, false, cartSubtotal, finalSubtotal,
                d.getDerivedDescription(), d.getDerivedTerms());
    }

    /**
     * BUY_X_GET_Y: {@code value} is discount per complete bundle of {@code buyQuantity} units on <strong>eligible</strong>
     * lines only. Total discount = {@code value * floor(eligibleQty / buyQuantity)}, capped by eligible line subtotals.
     * Allocation across lines is proportional to each line's share of eligible subtotal (for observability).
     */
    private BigDecimal computeBuyXGetYMerchandiseDiscount(Discount d, List<DiscountCartLine> eligible,
                                                          BigDecimal eligibleSubtotal) {
        if (eligible.isEmpty() || eligibleSubtotal.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(SCALE, RM);
        }
        
        int buyX = d.getBuyQuantity();
        int getY = d.getValue().intValue();
        if (buyX <= 0 || getY <= 0) {
            return BigDecimal.ZERO.setScale(SCALE, RM);
        }

        int bundleSize = buyX + getY;
        int totalQty = sumQuantity(eligible);
        int sets = totalQty / bundleSize;
        
        if (sets < 1) {
            return BigDecimal.ZERO.setScale(SCALE, RM);
        }

        int freeItemCount = sets * getY;

        List<BigDecimal> allItemPrices = new ArrayList<>();
        for (DiscountCartLine line : eligible) {
            if (line.quantity() <= 0) continue;
            BigDecimal unitPrice = line.lineSubtotal().divide(BigDecimal.valueOf(line.quantity()), SCALE + 4, RM);
            for (int i = 0; i < line.quantity(); i++) {
                allItemPrices.add(unitPrice);
            }
        }
        
        java.util.Collections.sort(allItemPrices);

        BigDecimal rawTotal = BigDecimal.ZERO;
        for (int i = 0; i < freeItemCount && i < allItemPrices.size(); i++) {
            rawTotal = rawTotal.add(allItemPrices.get(i));
        }

        BigDecimal totalDiscount = rawTotal.min(eligibleSubtotal).setScale(SCALE, RM);
        logDebugBuyXAllocation(d.getId(), eligible, eligibleSubtotal, totalDiscount);
        return totalDiscount;
    }

    private void logDebugBuyXAllocation(Long discountId, List<DiscountCartLine> eligible,
                                       BigDecimal eligibleSubtotal, BigDecimal totalDiscount) {
        if (!log.isDebugEnabled()) {
            return;
        }
        if (eligibleSubtotal.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        BigDecimal allocated = BigDecimal.ZERO;
        for (int i = 0; i < eligible.size(); i++) {
            DiscountCartLine line = eligible.get(i);
            BigDecimal share;
            if (i == eligible.size() - 1) {
                share = totalDiscount.subtract(allocated).setScale(SCALE, RM);
            } else {
                share = totalDiscount.multiply(line.lineSubtotal())
                        .divide(eligibleSubtotal, SCALE, RM);
                allocated = allocated.add(share);
            }
            log.debug("BUY_X_GET_Y discountId={} productId={} qty={} lineSubtotal={} allocatedDiscount={}",
                    discountId, line.productId(), line.quantity(), line.lineSubtotal(), share);
        }
    }

    private static BigDecimal resolveCartSubtotal(List<DiscountCartLine> lines, BigDecimal cartSubtotalOrNull) {
        if (lines != null && !lines.isEmpty()) {
            return lines.stream()
                    .map(DiscountCartLine::lineSubtotal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .setScale(SCALE, RM);
        }
        return safe(cartSubtotalOrNull).setScale(SCALE, RM);
    }

    private static BigDecimal safe(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    private static boolean withinGlobalUsageLimit(Discount d) {
        Integer limit = d.getUsageLimit();
        if (limit == null) {
            return true;
        }
        int used = d.getUsedCount() != null ? d.getUsedCount() : 0;
        return used < limit;
    }

    private static boolean requiresLineItems(Discount d) {
        if (d.getType() == DiscountType.BUY_X_GET_Y) {
            return true;
        }
        if (effectiveAppliesTo(d) != AppliesTo.ALL) {
            return true;
        }
        return effectiveMinRequirementType(d) == MinRequirementType.MIN_QUANTITY;
    }

    private static boolean scopeRequiresEligibility(Discount d) {
        return effectiveAppliesTo(d) != AppliesTo.ALL;
    }

    private static AppliesTo effectiveAppliesTo(Discount d) {
        return d.getAppliesTo() != null ? d.getAppliesTo() : AppliesTo.ALL;
    }

    private static MinRequirementType effectiveMinRequirementType(Discount d) {
        if (d.getMinRequirementType() != null) {
            return d.getMinRequirementType();
        }
        if (d.getMinCartValue() != null) {
            return MinRequirementType.MIN_AMOUNT;
        }
        return MinRequirementType.NONE;
    }

    private static BigDecimal effectiveMinRequirementValue(Discount d) {
        if (d.getMinRequirementValue() != null) {
            return d.getMinRequirementValue();
        }
        return d.getMinCartValue();
    }

    private List<DiscountCartLine> filterEligible(Discount d, List<DiscountCartLine> lines) {
        if (lines == null || lines.isEmpty()) {
            return List.of();
        }
        AppliesTo applies = effectiveAppliesTo(d);
        return switch (applies) {
            case ALL -> new ArrayList<>(lines);
            case SPECIFIC_PRODUCTS -> {
                Set<Long> ids = new HashSet<>(d.getSelectedProductIds());
                yield lines.stream().filter(l -> ids.contains(l.productId())).toList();
            }
            case SPECIFIC_CATEGORIES -> {
                Set<Long> cats = new HashSet<>(d.getSelectedCategoryIds());
                yield lines.stream()
                        .filter(l -> l.categoryId() != null && cats.contains(l.categoryId()))
                        .toList();
            }
        };
    }

    private static BigDecimal eligibleLinesSubtotal(List<DiscountCartLine> allLines,
                                                   List<DiscountCartLine> eligible,
                                                   AppliesTo applies,
                                                   BigDecimal cartFallback) {
        if (applies == AppliesTo.ALL) {
            if (allLines != null && !allLines.isEmpty()) {
                return sumSubtotals(allLines).max(BigDecimal.ZERO);
            }
            return cartFallback.max(BigDecimal.ZERO);
        }
        return eligible.stream()
                .map(DiscountCartLine::lineSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .max(BigDecimal.ZERO);
    }

    private static BigDecimal sumSubtotals(List<DiscountCartLine> lines) {
        return lines.stream()
                .map(DiscountCartLine::lineSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static int sumQuantity(List<DiscountCartLine> eligible) {
        return eligible.stream().mapToInt(DiscountCartLine::quantity).sum();
    }

    private static String typeTag(Discount d) {
        if (d == null || d.getType() == null) {
            return "n_a";
        }
        return d.getType().name();
    }
}
