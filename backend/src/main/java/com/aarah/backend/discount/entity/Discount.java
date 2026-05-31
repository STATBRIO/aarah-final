package com.aarah.backend.discount.entity;

import com.aarah.backend.discount.enums.AppliesTo;
import com.aarah.backend.discount.enums.DiscountType;
import com.aarah.backend.discount.enums.MinRequirementType;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Coupon / discount definition managed by admins.
 */
@Entity
@Table(name = "discounts", indexes = {
    @Index(name = "idx_discount_code",   columnList = "code"),
    @Index(name = "idx_discount_active", columnList = "active, expires_at")
})
public class Discount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DiscountType type;

    @Column(nullable = false)
    private BigDecimal value;

    /** Legacy minimum cart threshold; kept in sync for MIN_AMOUNT with {@link #minRequirementValue}. */
    @Column(name = "min_cart_value")
    private BigDecimal minCartValue;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Column(nullable = false)
    private boolean active = true;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(columnDefinition = "TEXT")
    private String terms;

    @Enumerated(EnumType.STRING)
    @Column(name = "applies_to")
    private AppliesTo appliesTo;

    @Enumerated(EnumType.STRING)
    @Column(name = "min_requirement_type")
    private MinRequirementType minRequirementType;

    @Column(name = "min_requirement_value", precision = 19, scale = 4)
    private BigDecimal minRequirementValue;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "discount_selected_category_ids", joinColumns = @JoinColumn(name = "discount_id"))
    @Column(name = "category_id")
    private List<Long> selectedCategoryIds = new ArrayList<>();

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "discount_selected_product_ids", joinColumns = @JoinColumn(name = "discount_id"))
    @Column(name = "product_id")
    private List<Long> selectedProductIds = new ArrayList<>();

    @Column(name = "usage_limit")
    private Integer usageLimit;

    @Column(name = "once_per_customer")
    private Boolean oncePerCustomer;

    /** Max successful uses per authenticated customer ({@code null} defaults to one use at enforcement time). */
    @Column(name = "per_user_limit")
    private Integer perUserLimit;

    @Column(name = "used_count")
    private Integer usedCount;

    @Column(name = "buy_quantity")
    private Integer buyQuantity;

    @Column(name = "start_date")
    private LocalDateTime startDate;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    void prePersist() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (usedCount == null) {
            usedCount = 0;
        }
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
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

    public BigDecimal getMinCartValue() {
        return minCartValue;
    }

    public void setMinCartValue(BigDecimal minCartValue) {
        this.minCartValue = minCartValue;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public AppliesTo getAppliesTo() {
        return appliesTo;
    }

    public void setAppliesTo(AppliesTo appliesTo) {
        this.appliesTo = appliesTo;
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

    public List<Long> getSelectedCategoryIds() {
        return selectedCategoryIds;
    }

    public void setSelectedCategoryIds(List<Long> selectedCategoryIds) {
        this.selectedCategoryIds = selectedCategoryIds != null ? new ArrayList<>(selectedCategoryIds) : new ArrayList<>();
    }

    public List<Long> getSelectedProductIds() {
        return selectedProductIds;
    }

    public void setSelectedProductIds(List<Long> selectedProductIds) {
        this.selectedProductIds = selectedProductIds != null ? new ArrayList<>(selectedProductIds) : new ArrayList<>();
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

    public Integer getBuyQuantity() {
        return buyQuantity;
    }

    public void setBuyQuantity(Integer buyQuantity) {
        this.buyQuantity = buyQuantity;
    }

    public LocalDateTime getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDateTime startDate) {
        this.startDate = startDate;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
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

    public String getDerivedDescription() {
        if (description != null && !description.isBlank()) {
            return description;
        }
        if (type == DiscountType.PERCENTAGE) {
            return "Get " + value + "% Off";
        } else if (type == DiscountType.FLAT) {
            return "Save ₹" + value;
        } else if (type == DiscountType.FREE_SHIPPING) {
            return "Free Shipping";
        }
        return "Special Offer";
    }

    public String getDerivedTerms() {
        if (terms != null && !terms.isBlank()) {
            return terms;
        }
        return "Terms apply";
    }
}
