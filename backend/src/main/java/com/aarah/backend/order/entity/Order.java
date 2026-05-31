package com.aarah.backend.order.entity;

import com.aarah.backend.order.enums.OrderStatus;
import com.aarah.backend.order.enums.PaymentStatus;
import com.aarah.backend.user.entity.User;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Entity representing a customer's order.
 *
 * <p>
 * This entity stores all information related to an order,
 * including:
 * - user details
 * - order status
 * - payment status
 * - total amount
 * - shipping address snapshot
 * </p>
 *
 * <p>
 * IMPORTANT:
 * This entity stores a snapshot of the shipping address.
 * It does NOT reference the Address table directly.
 * </p>
 *
 * <p>
 * This ensures that even if the user updates or deletes
 * their address later, the order retains the original
 * delivery information.
 * </p>
 *
 * Table: orders
 */
@Entity
@Table(name = "orders", indexes = {
    @Index(name = "idx_order_number",         columnList = "order_number"),
    @Index(name = "idx_order_user",           columnList = "user_id"),
    @Index(name = "idx_order_status",         columnList = "status"),
    @Index(name = "idx_order_payment_status", columnList = "payment_status"),
    @Index(name = "idx_order_created_at",     columnList = "created_at")
})
public class Order {

    /**
     * Primary key (internal use only).
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Public order number shown to users.
     * Example: ARH-1001 (new). Legacy rows may use ARH-{timestamp}.
     */
    @Column(name = "order_number", nullable = false, unique = true)
    private String orderNumber;

    /**
     * User who placed the order.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /**
     * Current status of the order.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private OrderStatus status;

    /**
     * Current payment status.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false)
    private PaymentStatus paymentStatus;

    /**
     * Total amount of the order.
     */
    @Column(name = "total_amount", nullable = false)
    private BigDecimal totalAmount;

    /**
     * Merchandise total after discounts (excluding shipping). Null on legacy rows before this column existed.
     */
    @Column(name = "merchandise_total")
    private BigDecimal merchandiseTotal;

    /**
     * Shipping charged on this order. Null on legacy rows.
     */
    @Column(name = "shipping_amount")
    private BigDecimal shippingAmount;

    /**
     * Coupon applied at checkout (usage counted after payment success). Null if no coupon.
     */
    @Column(name = "applied_discount_id")
    private Long appliedDiscountId;

    /* ==================== SHIPPING ADDRESS SNAPSHOT ==================== */

    /**
     * First name for shipping.
     */
    @Column(name = "shipping_first_name", nullable = false)
    private String shippingFirstName;

    /**
     * Last name for shipping.
     */
    @Column(name = "shipping_last_name", nullable = false)
    private String shippingLastName;

    /**
     * Contact phone number for delivery.
     */
    @Column(name = "shipping_phone", nullable = false)
    private String shippingPhone;

    /**
     * Address line 1.
     */
    @Column(name = "shipping_address_line1", nullable = false)
    private String shippingAddressLine1;

    /**
     * Address line 2 (optional).
     */
    @Column(name = "shipping_address_line2")
    private String shippingAddressLine2;

    /**
     * City.
     */
    @Column(name = "shipping_city", nullable = false)
    private String shippingCity;

    /**
     * State.
     */
    @Column(name = "shipping_state", nullable = false)
    private String shippingState;

    /**
     * Postal code.
     */
    @Column(name = "shipping_postal_code", nullable = false)
    private String shippingPostalCode;

    /**
     * Country.
     */
    @Column(name = "shipping_country", nullable = false)
    private String shippingCountry;

    /**
     * Courier partner name for shipment tracking.
     */
    @Column(name = "courier_name")
    private String courierName;

    /**
     * External tracking id supplied by courier.
     */
    @Column(name = "tracking_id")
    private String trackingId;

    /**
     * Hash of cart lines + address + coupon for duplicate checkout prevention.
     */
    @Column(name = "cart_fingerprint", length = 64)
    private String cartFingerprint;

    /**
     * Client-supplied idempotency key for POST /api/orders (optional).
     */
    @Column(name = "idempotency_key", length = 64)
    private String idempotencyKey;

    /**
     * Links order to checkout session when created via session fulfillment (Phase 3).
     */
    @Column(name = "checkout_session_id", length = 36)
    private String checkoutSessionId;

    /* ==================== TIMESTAMPS ==================== */

    /**
     * Order creation timestamp.
     */
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    /**
     * Last update timestamp.
     */
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /**
     * Default constructor required by JPA.
     */
    public Order() {
    }

    /* ==================== Getters and Setters ==================== */

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public void setOrderNumber(String orderNumber) {
        this.orderNumber = orderNumber;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(PaymentStatus paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public BigDecimal getMerchandiseTotal() {
        return merchandiseTotal;
    }

    public void setMerchandiseTotal(BigDecimal merchandiseTotal) {
        this.merchandiseTotal = merchandiseTotal;
    }

    public BigDecimal getShippingAmount() {
        return shippingAmount;
    }

    public void setShippingAmount(BigDecimal shippingAmount) {
        this.shippingAmount = shippingAmount;
    }

    public Long getAppliedDiscountId() {
        return appliedDiscountId;
    }

    public void setAppliedDiscountId(Long appliedDiscountId) {
        this.appliedDiscountId = appliedDiscountId;
    }

    public String getShippingFirstName() {
        return shippingFirstName;
    }

    public void setShippingFirstName(String shippingFirstName) {
        this.shippingFirstName = shippingFirstName;
    }

    public String getShippingLastName() {
        return shippingLastName;
    }

    public void setShippingLastName(String shippingLastName) {
        this.shippingLastName = shippingLastName;
    }

    public String getShippingPhone() {
        return shippingPhone;
    }

    public void setShippingPhone(String shippingPhone) {
        this.shippingPhone = shippingPhone;
    }

    public String getShippingAddressLine1() {
        return shippingAddressLine1;
    }

    public void setShippingAddressLine1(String shippingAddressLine1) {
        this.shippingAddressLine1 = shippingAddressLine1;
    }

    public String getShippingAddressLine2() {
        return shippingAddressLine2;
    }

    public void setShippingAddressLine2(String shippingAddressLine2) {
        this.shippingAddressLine2 = shippingAddressLine2;
    }

    public String getShippingCity() {
        return shippingCity;
    }

    public void setShippingCity(String shippingCity) {
        this.shippingCity = shippingCity;
    }

    public String getShippingState() {
        return shippingState;
    }

    public void setShippingState(String shippingState) {
        this.shippingState = shippingState;
    }

    public String getShippingPostalCode() {
        return shippingPostalCode;
    }

    public void setShippingPostalCode(String shippingPostalCode) {
        this.shippingPostalCode = shippingPostalCode;
    }

    public String getShippingCountry() {
        return shippingCountry;
    }

    public void setShippingCountry(String shippingCountry) {
        this.shippingCountry = shippingCountry;
    }

    public String getCourierName() {
        return courierName;
    }

    public void setCourierName(String courierName) {
        this.courierName = courierName;
    }

    public String getTrackingId() {
        return trackingId;
    }

    public void setTrackingId(String trackingId) {
        this.trackingId = trackingId;
    }

    public String getCartFingerprint() {
        return cartFingerprint;
    }

    public void setCartFingerprint(String cartFingerprint) {
        this.cartFingerprint = cartFingerprint;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }

    public String getCheckoutSessionId() {
        return checkoutSessionId;
    }

    public void setCheckoutSessionId(String checkoutSessionId) {
        this.checkoutSessionId = checkoutSessionId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}