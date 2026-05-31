package com.aarah.backend.order.dto;

import com.aarah.backend.order.enums.OrderStatus;
import com.aarah.backend.order.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO representing the response of an order.
 *
 * <p>
 * This DTO is used to send order details to both
 * users and admins.
 * </p>
 */
public class OrderResponse {

    /**
     * Internal order id (used by /api/user/orders/{id}/cancel).
     */
    private Long id;

    /**
     * Public order number.
     */
    private String orderNumber;

    /**
     * Current order status.
     */
    private OrderStatus status;

    /**
     * Payment status.
     */
    private PaymentStatus paymentStatus;

    /**
     * True when order is unpaid PENDING (payment not completed); hidden from default history.
     */
    private boolean paymentIncomplete;

    /**
     * Total order amount.
     */
    private BigDecimal totalAmount;

    /**
     * Merchandise after discounts (excludes shipping). Absent on older orders.
     */
    private BigDecimal merchandiseTotal;

    /**
     * Shipping charged. Absent on older orders.
     */
    private BigDecimal shippingAmount;

    /**
     * Order creation timestamp.
     */
    private LocalDateTime createdAt;

    /**
     * Shipping full name.
     */
    private String shippingName;

    /**
     * Shipping phone.
     */
    private String shippingPhone;

    /**
     * Shipping address line 1.
     */
    private String shippingAddressLine1;

    /**
     * Shipping address line 2.
     */
    private String shippingAddressLine2;

    /**
     * Shipping city.
     */
    private String shippingCity;

    /**
     * Shipping state.
     */
    private String shippingState;

    /**
     * Shipping postal code.
     */
    private String shippingPostalCode;

    /**
     * Shipping country.
     */
    private String shippingCountry;

    /**
     * Courier partner name for shipment tracking.
     */
    private String courierName;

    /**
     * External shipment tracking id.
     */
    private String trackingId;

    /**
     * List of order items.
     */
    private List<OrderItemResponse> items;

    public OrderResponse() {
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

    public boolean isPaymentIncomplete() {
        return paymentIncomplete;
    }

    public void setPaymentIncomplete(boolean paymentIncomplete) {
        this.paymentIncomplete = paymentIncomplete;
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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getShippingName() {
        return shippingName;
    }

    public void setShippingName(String shippingName) {
        this.shippingName = shippingName;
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

    public List<OrderItemResponse> getItems() {
        return items;
    }

    public void setItems(List<OrderItemResponse> items) {
        this.items = items;
    }
}