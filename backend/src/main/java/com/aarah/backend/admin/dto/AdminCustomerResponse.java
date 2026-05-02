package com.aarah.backend.admin.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Customer row for admin Customer Manager (matches frontend {@code Customer} shape).
 */
public class AdminCustomerResponse {

    private String id;
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private String altPhone;
    private String gender;
    private String dob;
    private String avatar;
    private String status;
    private String loyaltyTier;
    private int loyaltyPoints;
    private BigDecimal totalSpend;
    private int totalOrders;
    private int cancelledOrders;
    private BigDecimal avgOrderValue;
    private String source;
    private String lastActiveAt;
    private String createdAt;
    private int wishlistCount;
    private int reviewCount;
    private int couponUsageCount;
    private String referralCode;
    private List<String> tags = new ArrayList<>();
    private List<Object> addresses = new ArrayList<>();
    private List<Object> notes = new ArrayList<>();
    private List<Object> activity = new ArrayList<>();
    private List<Object> orders = new ArrayList<>();

    public AdminCustomerResponse() {
    }

    /**
     * Builds a full row for the Customer Manager list / drawer shell.
     */
    public static AdminCustomerResponse build(
            String id,
            String firstName,
            String lastName,
            String email,
            String phone,
            String statusDisplay,
            String loyaltyTier,
            int loyaltyPoints,
            BigDecimal totalSpend,
            int totalOrders,
            int cancelledOrders,
            String lastActiveAtIso,
            String createdAtIso,
            String source) {
        AdminCustomerResponse r = new AdminCustomerResponse();
        r.id = id;
        r.firstName = firstName;
        r.lastName = lastName;
        r.email = email;
        r.phone = phone;
        r.altPhone = "";
        r.gender = "";
        r.dob = "";
        r.avatar = initials(firstName, lastName);
        r.status = statusDisplay;
        r.loyaltyTier = loyaltyTier;
        r.loyaltyPoints = loyaltyPoints;
        r.totalSpend = totalSpend != null ? totalSpend.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        r.totalOrders = totalOrders;
        r.cancelledOrders = cancelledOrders;
        if (totalOrders > 0 && totalSpend != null) {
            r.avgOrderValue = totalSpend.divide(BigDecimal.valueOf(totalOrders), 2, RoundingMode.HALF_UP);
        } else {
            r.avgOrderValue = BigDecimal.ZERO;
        }
        r.source = source != null ? source : "Web";
        r.lastActiveAt = lastActiveAtIso;
        r.createdAt = createdAtIso;
        r.wishlistCount = 0;
        r.reviewCount = 0;
        r.couponUsageCount = 0;
        r.referralCode = null;
        r.tags = new ArrayList<>();
        r.addresses = new ArrayList<>();
        r.notes = new ArrayList<>();
        r.activity = new ArrayList<>();
        r.orders = new ArrayList<>();
        return r;
    }

    private static String initials(String firstName, String lastName) {
        String a = firstName != null && !firstName.isBlank() ? firstName.substring(0, 1) : "";
        String b = lastName != null && !lastName.isBlank() ? lastName.substring(0, 1) : "";
        return (a + b).toUpperCase();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getAltPhone() {
        return altPhone;
    }

    public void setAltPhone(String altPhone) {
        this.altPhone = altPhone;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getDob() {
        return dob;
    }

    public void setDob(String dob) {
        this.dob = dob;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getLoyaltyTier() {
        return loyaltyTier;
    }

    public void setLoyaltyTier(String loyaltyTier) {
        this.loyaltyTier = loyaltyTier;
    }

    public int getLoyaltyPoints() {
        return loyaltyPoints;
    }

    public void setLoyaltyPoints(int loyaltyPoints) {
        this.loyaltyPoints = loyaltyPoints;
    }

    public BigDecimal getTotalSpend() {
        return totalSpend;
    }

    public void setTotalSpend(BigDecimal totalSpend) {
        this.totalSpend = totalSpend;
    }

    public int getTotalOrders() {
        return totalOrders;
    }

    public void setTotalOrders(int totalOrders) {
        this.totalOrders = totalOrders;
    }

    public int getCancelledOrders() {
        return cancelledOrders;
    }

    public void setCancelledOrders(int cancelledOrders) {
        this.cancelledOrders = cancelledOrders;
    }

    public BigDecimal getAvgOrderValue() {
        return avgOrderValue;
    }

    public void setAvgOrderValue(BigDecimal avgOrderValue) {
        this.avgOrderValue = avgOrderValue;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getLastActiveAt() {
        return lastActiveAt;
    }

    public void setLastActiveAt(String lastActiveAt) {
        this.lastActiveAt = lastActiveAt;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public int getWishlistCount() {
        return wishlistCount;
    }

    public void setWishlistCount(int wishlistCount) {
        this.wishlistCount = wishlistCount;
    }

    public int getReviewCount() {
        return reviewCount;
    }

    public void setReviewCount(int reviewCount) {
        this.reviewCount = reviewCount;
    }

    public int getCouponUsageCount() {
        return couponUsageCount;
    }

    public void setCouponUsageCount(int couponUsageCount) {
        this.couponUsageCount = couponUsageCount;
    }

    public String getReferralCode() {
        return referralCode;
    }

    public void setReferralCode(String referralCode) {
        this.referralCode = referralCode;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
    }

    public List<Object> getAddresses() {
        return addresses;
    }

    public void setAddresses(List<Object> addresses) {
        this.addresses = addresses;
    }

    public List<Object> getNotes() {
        return notes;
    }

    public void setNotes(List<Object> notes) {
        this.notes = notes;
    }

    public List<Object> getActivity() {
        return activity;
    }

    public void setActivity(List<Object> activity) {
        this.activity = activity;
    }

    public List<Object> getOrders() {
        return orders;
    }

    public void setOrders(List<Object> orders) {
        this.orders = orders;
    }
}
