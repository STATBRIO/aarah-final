package com.aarah.backend.discount.dto;

import com.aarah.backend.discount.enums.AppliesTo;
import com.aarah.backend.discount.enums.DiscountType;
import com.aarah.backend.discount.enums.MinRequirementType;
import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Create discount body — matches admin frontend JSON. Legacy fields kept for backward compatibility.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class DiscountRequest {

    @NotBlank
    private String code;

    @NotNull
    private DiscountType type;

    @NotNull
    private BigDecimal value;

    @JsonProperty("buyQuantity")
    @JsonAlias({ "buy_quantity" })
    private Integer buyQuantity;

    @JsonProperty("minRequirementType")
    @JsonAlias({ "min_requirement_type" })
    private MinRequirementType minRequirementType;

    @JsonProperty("minRequirementValue")
    @JsonAlias({ "min_requirement_value" })
    private BigDecimal minRequirementValue;

    @JsonProperty("appliesTo")
    @JsonAlias({ "applies_to" })
    private AppliesTo appliesTo;

    @JsonProperty("selectedCategoryIds")
    @JsonAlias({ "selected_category_ids" })
    private List<Long> selectedCategoryIds = new ArrayList<>();

    @JsonProperty("selectedProductIds")
    @JsonAlias({ "selected_product_ids" })
    private List<Long> selectedProductIds = new ArrayList<>();

    @JsonProperty("startDate")
    @JsonAlias({ "start_date" })
    private LocalDateTime startDate;

    @JsonProperty("endDate")
    @JsonAlias({ "end_date" })
    private LocalDateTime endDate;

    @JsonProperty("usageLimit")
    @JsonAlias({ "usage_limit" })
    private Integer usageLimit;

    @JsonProperty("oncePerCustomer")
    @JsonAlias({ "once_per_customer" })
    private Boolean oncePerCustomer;

    @JsonProperty("perUserLimit")
    @JsonAlias({ "per_user_limit" })
    private Integer perUserLimit;

    @JsonProperty("isActive")
    @JsonAlias({ "is_active" })
    private Boolean isActive;

    private String description;
    private String terms;

    /** Legacy: maps to {@link #endDate} / expiresAt when {@code endDate} is absent. */
    @JsonAlias({ "expiresAt", "expires_at" })
    private LocalDateTime expiresAt;

    /** Legacy: maps to cart minimum when new requirement fields are absent. */
    @JsonAlias({ "minCartValue", "min_cart_value" })
    private BigDecimal minCartValue;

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

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }

    public BigDecimal getMinCartValue() {
        return minCartValue;
    }

    public void setMinCartValue(BigDecimal minCartValue) {
        this.minCartValue = minCartValue;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getTerms() {
        return terms;
    }

    public void setTerms(String terms) {
        this.terms = terms;
    }
}
