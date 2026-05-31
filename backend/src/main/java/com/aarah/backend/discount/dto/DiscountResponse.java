package com.aarah.backend.discount.dto;

import com.aarah.backend.discount.enums.AppliesTo;
import com.aarah.backend.discount.enums.DiscountType;
import com.aarah.backend.discount.enums.MinRequirementType;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Discount exposed to API clients — JSON field names match the admin frontend contract.
 */
public class DiscountResponse {

    private Long id;
    private String code;
    private DiscountType type;
    private BigDecimal value;
    private Integer buyQuantity;
    private MinRequirementType minRequirementType;
    private BigDecimal minRequirementValue;
    private AppliesTo appliesTo;
    private List<Long> selectedCategoryIds = new ArrayList<>();
    private List<Long> selectedProductIds = new ArrayList<>();
    private LocalDateTime startDate;
    /** Same as DB {@code expires_at}; exposed as {@code endDate} to the frontend. */
    private LocalDateTime endDate;
    private String desc;
    private String terms;

    /** Legacy DB column {@code min_cart_value} — always exposed for older clients. */
    private BigDecimal minCartValue;

    private Integer usageLimit;
    private Boolean oncePerCustomer;
    private Integer perUserLimit;
    private Integer usedCount;
    private boolean active;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public DiscountType getType() {
        return type;
    }

    public void setType(DiscountType type) {
        this.type = type;
    }

    public BigDecimal getValue() {
        return value;
    }

    public void setValue(BigDecimal value) {
        this.value = value;
    }

    public Integer getBuyQuantity() {
        return buyQuantity;
    }

    public void setBuyQuantity(Integer buyQuantity) {
        this.buyQuantity = buyQuantity;
    }

    public MinRequirementType getMinRequirementType() {
        return minRequirementType;
    }

    public void setMinRequirementType(MinRequirementType minRequirementType) {
        this.minRequirementType = minRequirementType;
    }

    public BigDecimal getMinRequirementValue() {
        return minRequirementValue;
    }

    public void setMinRequirementValue(BigDecimal minRequirementValue) {
        this.minRequirementValue = minRequirementValue;
    }

    public AppliesTo getAppliesTo() {
        return appliesTo;
    }

    public void setAppliesTo(AppliesTo appliesTo) {
        this.appliesTo = appliesTo;
    }

    public List<Long> getSelectedCategoryIds() {
        return selectedCategoryIds;
    }

    public void setSelectedCategoryIds(List<Long> selectedCategoryIds) {
        this.selectedCategoryIds = selectedCategoryIds != null ? selectedCategoryIds : new ArrayList<>();
    }

    public List<Long> getSelectedProductIds() {
        return selectedProductIds;
    }

    public void setSelectedProductIds(List<Long> selectedProductIds) {
        this.selectedProductIds = selectedProductIds != null ? selectedProductIds : new ArrayList<>();
    }

    public LocalDateTime getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDateTime startDate) {
        this.startDate = startDate;
    }

    public LocalDateTime getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDateTime endDate) {
        this.endDate = endDate;
    }

    /**
     * Legacy — same instant as {@link #getEndDate()}.
     */
    public LocalDateTime getExpiresAt() {
        return endDate;
    }

    public void setExpiresAt(LocalDateTime expiresAt) {
        this.endDate = expiresAt;
    }

    public BigDecimal getMinCartValue() {
        return minCartValue;
    }

    public void setMinCartValue(BigDecimal minCartValue) {
        this.minCartValue = minCartValue;
    }

    public Integer getUsageLimit() {
        return usageLimit;
    }

    public void setUsageLimit(Integer usageLimit) {
        this.usageLimit = usageLimit;
    }

    public Boolean getOncePerCustomer() {
        return oncePerCustomer;
    }

    public void setOncePerCustomer(Boolean oncePerCustomer) {
        this.oncePerCustomer = oncePerCustomer;
    }

    public Integer getPerUserLimit() {
        return perUserLimit;
    }

    public void setPerUserLimit(Integer perUserLimit) {
        this.perUserLimit = perUserLimit;
    }

    public Integer getUsedCount() {
        return usedCount;
    }

    public void setUsedCount(Integer usedCount) {
        this.usedCount = usedCount;
    }

    @JsonProperty("isActive")
    public boolean getIsActive() {
        return active;
    }

    @JsonProperty("minOrderValue")
    public BigDecimal getMinOrderValue() {
        return minRequirementValue;
    }

    public String getDesc() {
        return desc;
    }

    public void setDesc(String desc) {
        this.desc = desc;
    }

    public String getTerms() {
        return terms;
    }

    public void setTerms(String terms) {
        this.terms = terms;
    }

    public void setIsActive(boolean active) {
        this.active = active;
    }

    /** Legacy accessor — ignored for JSON to avoid duplicating {@code isActive}. */
    @JsonIgnore
    public boolean isActive() {
        return active;
    }
}
