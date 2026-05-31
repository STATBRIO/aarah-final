package com.aarah.backend.discount.service.impl;

import com.aarah.backend.discount.dto.*;
import com.aarah.backend.discount.engine.DiscountCartLine;
import com.aarah.backend.discount.engine.DiscountEngine;
import com.aarah.backend.discount.entity.Discount;
import com.aarah.backend.discount.enums.AppliesTo;
import com.aarah.backend.discount.enums.DiscountType;
import com.aarah.backend.discount.enums.MinRequirementType;
import com.aarah.backend.discount.repository.DiscountRepository;
import com.aarah.backend.discount.service.DiscountService;
import com.aarah.backend.exception.BadRequestException;
import com.aarah.backend.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Coupon rules: expiry, minimum cart, flat vs percentage, scopes, usage limits.
 */
@Service
public class DiscountServiceImpl implements DiscountService {

    private final DiscountRepository discountRepository;
    private final DiscountEngine discountEngine;

    public DiscountServiceImpl(DiscountRepository discountRepository, DiscountEngine discountEngine) {
        this.discountRepository = discountRepository;
        this.discountEngine = discountEngine;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DiscountResponse> listAll() {
        return discountRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public DiscountResponse create(DiscountRequest request) {
        if (discountRepository.existsByCodeIgnoreCase(request.getCode().trim())) {
            throw new BadRequestException("Code already exists");
        }
        Discount d = new Discount();
        d.setCode(request.getCode().trim().toUpperCase());
        applyCreateFields(d, request);
        validateBusinessRules(d);
        validateValue(d);
        return toResponse(discountRepository.save(d));
    }

    @Override
    @Transactional
    public DiscountResponse patch(DiscountPatchRequest request) {
        Discount d = discountRepository.findById(request.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Discount not found"));
        mergePatch(d, request);
        validateBusinessRules(d);
        validateValue(d);
        return toResponse(discountRepository.save(d));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Discount d = discountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Discount not found"));
        d.setActive(false);
        discountRepository.save(d);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DiscountResponse> listActiveStorefront() {
        LocalDateTime now = LocalDateTime.now();
        return discountRepository.findByActiveIsTrue().stream()
                .filter(d -> d.getExpiresAt() == null || d.getExpiresAt().isAfter(now))
                .filter(d -> d.getStartDate() == null || !d.getStartDate().isAfter(now))
                .filter(this::withinUsageLimit)
                .map(this::toResponse)
                .toList();
    }

    private boolean withinUsageLimit(Discount d) {
        Integer limit = d.getUsageLimit();
        if (limit == null) {
            return true;
        }
        int used = d.getUsedCount() != null ? d.getUsedCount() : 0;
        return used < limit;
    }

    @Override
    @Transactional(readOnly = true)
    public DiscountValidateResponse validate(DiscountValidateRequest request) {
        return validate(request, null);
    }

    @Override
    @Transactional(readOnly = true)
    public DiscountValidateResponse validate(DiscountValidateRequest request, Long userId) {
        List<DiscountCartLine> lines = discountEngine.normalizeLines(request.getCartLines());
        BigDecimal resolvedSubtotal;
        if (!lines.isEmpty()) {
            resolvedSubtotal = lines.stream()
                    .map(DiscountCartLine::lineSubtotal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        } else if (request.getCartSubtotal() != null) {
            resolvedSubtotal = request.getCartSubtotal();
        } else {
            return new DiscountValidateResponse(false, "cartSubtotal or cartLines is required",
                    BigDecimal.ZERO, false, BigDecimal.ZERO);
        }

        return discountEngine.evaluatePreview(request.getCode().trim(), lines, resolvedSubtotal, userId)
                .toValidateResponse();
    }

    private void applyCreateFields(Discount d, DiscountRequest request) {
        d.setType(request.getType());
        d.setValue(request.getValue());
        d.setBuyQuantity(request.getBuyQuantity());

        MinRequirementType mrt = resolveMinRequirementType(request);
        BigDecimal minReqVal = resolveMinRequirementValue(request, mrt);
        applyMinRequirements(d, mrt, minReqVal);

        AppliesTo appliesTo = request.getAppliesTo() != null ? request.getAppliesTo() : AppliesTo.ALL;
        d.setAppliesTo(appliesTo);
        d.setSelectedCategoryIds(request.getSelectedCategoryIds());
        d.setSelectedProductIds(request.getSelectedProductIds());

        d.setStartDate(request.getStartDate());
        d.setExpiresAt(resolveEndDate(request));

        d.setUsageLimit(request.getUsageLimit());
        d.setOncePerCustomer(request.getOncePerCustomer() != null ? request.getOncePerCustomer() : Boolean.TRUE);
        if (request.getPerUserLimit() != null && request.getPerUserLimit() > 0) {
            d.setPerUserLimit(request.getPerUserLimit());
        } else {
            d.setPerUserLimit(1);
        }
        d.setActive(Boolean.TRUE.equals(request.getIsActive()) || request.getIsActive() == null);
        d.setDescription(request.getDescription());
        d.setTerms(request.getTerms());
    }

    private void mergePatch(Discount d, DiscountPatchRequest patch) {
        if (patch.getCode() != null) {
            d.setCode(patch.getCode().trim().toUpperCase());
        }
        if (patch.getType() != null) {
            d.setType(patch.getType());
        }
        if (patch.getValue() != null) {
            d.setValue(patch.getValue());
        }
        if (patch.getBuyQuantity() != null) {
            d.setBuyQuantity(patch.getBuyQuantity());
        }

        if (patch.getMinRequirementType() != null
                || patch.getMinRequirementValue() != null
                || patch.getMinCartValue() != null) {

            MinRequirementType mrt;
            if (patch.getMinRequirementType() != null) {
                mrt = patch.getMinRequirementType();
            } else if (patch.getMinCartValue() != null) {
                mrt = MinRequirementType.MIN_AMOUNT;
            } else {
                mrt = effectiveMinRequirementType(d);
            }

            BigDecimal minReqVal;
            if (patch.getMinRequirementValue() != null) {
                minReqVal = patch.getMinRequirementValue();
            } else if (patch.getMinCartValue() != null && mrt == MinRequirementType.MIN_AMOUNT) {
                minReqVal = patch.getMinCartValue();
            } else if (patch.getMinRequirementType() != null) {
                minReqVal = switch (mrt) {
                    case NONE -> null;
                    case MIN_AMOUNT -> firstNonNull(d.getMinRequirementValue(), d.getMinCartValue());
                    case MIN_QUANTITY -> d.getMinRequirementValue();
                };
            } else {
                minReqVal = firstNonNull(
                        d.getMinRequirementValue(),
                        mrt == MinRequirementType.MIN_AMOUNT ? d.getMinCartValue() : null);
            }

            applyMinRequirements(d, mrt, minReqVal);
        }

        if (patch.getAppliesTo() != null) {
            d.setAppliesTo(patch.getAppliesTo());
        }
        if (patch.getSelectedCategoryIds() != null) {
            d.setSelectedCategoryIds(patch.getSelectedCategoryIds());
        }
        if (patch.getSelectedProductIds() != null) {
            d.setSelectedProductIds(patch.getSelectedProductIds());
        }
        if (patch.getStartDate() != null) {
            d.setStartDate(patch.getStartDate());
        }

        if (patch.getEndDate() != null || patch.getExpiresAt() != null) {
            d.setExpiresAt(patch.getEndDate() != null ? patch.getEndDate() : patch.getExpiresAt());
        }

        if (patch.getUsageLimit() != null) {
            d.setUsageLimit(patch.getUsageLimit());
        }
        if (patch.getOncePerCustomer() != null) {
            d.setOncePerCustomer(patch.getOncePerCustomer());
            if (Boolean.TRUE.equals(patch.getOncePerCustomer())) {
                d.setPerUserLimit(1);
            }
        }
        if (patch.getPerUserLimit() != null) {
            d.setPerUserLimit(patch.getPerUserLimit());
        }
        if (patch.getIsActive() != null) {
            d.setActive(patch.getIsActive());
        }
        if (patch.getDescription() != null) {
            d.setDescription(patch.getDescription());
        }
        if (patch.getTerms() != null) {
            d.setTerms(patch.getTerms());
        }
    }

    private static LocalDateTime resolveEndDate(DiscountRequest request) {
        if (request.getEndDate() != null) {
            return request.getEndDate();
        }
        return request.getExpiresAt();
    }

    private static MinRequirementType resolveMinRequirementType(DiscountRequest request) {
        MinRequirementType mrt = request.getMinRequirementType();
        if (mrt == null && request.getMinCartValue() != null) {
            return MinRequirementType.MIN_AMOUNT;
        }
        if (mrt == null) {
            return MinRequirementType.NONE;
        }
        return mrt;
    }

    private static BigDecimal resolveMinRequirementValue(DiscountRequest request, MinRequirementType mrt) {
        BigDecimal v = request.getMinRequirementValue();
        if (v == null && mrt == MinRequirementType.MIN_AMOUNT && request.getMinCartValue() != null) {
            return request.getMinCartValue();
        }
        return v;
    }

    /**
     * Persists requirement type/value and mirrors {@code min_cart_value} when type is MIN_AMOUNT (storefront compat).
     */
    private static void applyMinRequirements(Discount d, MinRequirementType mrt, BigDecimal minReqVal) {
        d.setMinRequirementType(mrt);
        d.setMinRequirementValue(minReqVal);
        if (mrt == MinRequirementType.MIN_AMOUNT && minReqVal != null) {
            d.setMinCartValue(minReqVal);
        } else {
            d.setMinCartValue(null);
        }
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

    private static BigDecimal firstNonNull(BigDecimal a, BigDecimal b) {
        return a != null ? a : b;
    }

    private static AppliesTo effectiveAppliesTo(Discount d) {
        return d.getAppliesTo() != null ? d.getAppliesTo() : AppliesTo.ALL;
    }

    private void validateBusinessRules(Discount d) {
        if (d.getType() == DiscountType.BUY_X_GET_Y) {
            if (d.getBuyQuantity() == null || d.getBuyQuantity() <= 0) {
                throw new BadRequestException("buyQuantity is required for BUY_X_GET_Y");
            }
        }

        MinRequirementType mrt = effectiveMinRequirementType(d);
        if (mrt == MinRequirementType.MIN_AMOUNT) {
            BigDecimal minVal = effectiveMinRequirementValue(d);
            if (minVal == null) {
                throw new BadRequestException("minRequirementValue is required when minRequirementType is min_amount");
            }
        }
        if (mrt == MinRequirementType.MIN_QUANTITY && d.getMinRequirementValue() == null) {
            throw new BadRequestException("minRequirementValue is required when minRequirementType is min_quantity");
        }

        AppliesTo appliesTo = effectiveAppliesTo(d);
        if (appliesTo == AppliesTo.SPECIFIC_CATEGORIES) {
            if (d.getSelectedCategoryIds() == null || d.getSelectedCategoryIds().isEmpty()) {
                throw new BadRequestException("selectedCategoryIds is required when appliesTo is specific_categories");
            }
        }
        if (appliesTo == AppliesTo.SPECIFIC_PRODUCTS) {
            if (d.getSelectedProductIds() == null || d.getSelectedProductIds().isEmpty()) {
                throw new BadRequestException("selectedProductIds is required when appliesTo is specific_products");
            }
        }
    }

    private void validateValue(Discount d) {
        DiscountType type = d.getType();
        BigDecimal value = d.getValue();
        if (type == DiscountType.PERCENTAGE) {
            if (value.compareTo(BigDecimal.ZERO) < 0 || value.compareTo(new BigDecimal("100")) > 0) {
                throw new BadRequestException("Percentage must be between 0 and 100");
            }
        } else if (type == DiscountType.FLAT || type == DiscountType.BUY_X_GET_Y) {
            if (value.compareTo(BigDecimal.ZERO) < 0) {
                throw new BadRequestException("Amount must be non-negative");
            }
        } else if (type == DiscountType.FREE_SHIPPING) {
            if (value.compareTo(BigDecimal.ZERO) < 0) {
                throw new BadRequestException("Value must be non-negative");
            }
        }
    }

    private DiscountResponse toResponse(Discount d) {
        MinRequirementType mrt = d.getMinRequirementType();
        BigDecimal minReq = d.getMinRequirementValue();
        if (mrt == null && d.getMinCartValue() != null) {
            mrt = MinRequirementType.MIN_AMOUNT;
        }
        if (mrt == null) {
            mrt = MinRequirementType.NONE;
        }
        if (minReq == null && mrt == MinRequirementType.MIN_AMOUNT && d.getMinCartValue() != null) {
            minReq = d.getMinCartValue();
        }

        AppliesTo appliesTo = d.getAppliesTo() != null ? d.getAppliesTo() : AppliesTo.ALL;

        DiscountResponse r = new DiscountResponse();
        r.setId(d.getId());
        r.setCode(d.getCode());
        r.setType(d.getType());
        r.setValue(d.getValue());
        r.setBuyQuantity(d.getBuyQuantity());
        r.setMinRequirementType(mrt);
        r.setMinRequirementValue(minReq);
        r.setAppliesTo(appliesTo);
        r.setSelectedCategoryIds(new ArrayList<>(d.getSelectedCategoryIds()));
        r.setSelectedProductIds(new ArrayList<>(d.getSelectedProductIds()));
        r.setStartDate(d.getStartDate());
        r.setEndDate(d.getExpiresAt());
        r.setMinCartValue(d.getMinCartValue());
        r.setUsageLimit(d.getUsageLimit());
        r.setOncePerCustomer(d.getOncePerCustomer());
        r.setPerUserLimit(d.getPerUserLimit());
        r.setUsedCount(d.getUsedCount() != null ? d.getUsedCount() : 0);
        r.setIsActive(d.isActive());

        String derivedDesc = d.getDescription();
        if (derivedDesc == null || derivedDesc.isBlank()) {
            if (d.getType() == DiscountType.PERCENTAGE) {
                derivedDesc = "Get " + d.getValue() + "% Off";
            } else if (d.getType() == DiscountType.FLAT) {
                derivedDesc = "Save ₹" + d.getValue();
            } else if (d.getType() == DiscountType.FREE_SHIPPING) {
                derivedDesc = "Free Shipping";
            } else {
                derivedDesc = "Special Offer";
            }
        }
        r.setDesc(derivedDesc);
        r.setTerms(d.getTerms() != null ? d.getTerms() : "Terms apply");
        return r;
    }
}
