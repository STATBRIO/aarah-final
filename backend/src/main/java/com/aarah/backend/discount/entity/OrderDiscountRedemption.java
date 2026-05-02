package com.aarah.backend.discount.entity;

import com.aarah.backend.discount.enums.RedemptionStatus;
import jakarta.persistence.*;
import org.hibernate.annotations.Check;

import java.time.LocalDateTime;

/**
 * One row per order that consumed a coupon — ensures idempotent usage accounting on payment confirmation.
 */
@Entity
@Table(name = "order_discount_redemptions",
        uniqueConstraints = @UniqueConstraint(name = "uk_order_discount_redemption_order", columnNames = "order_id"))
@Check(constraints = "status IN ('ACTIVE', 'REVERSED')")
public class OrderDiscountRedemption {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "discount_id", nullable = false)
    private Long discountId;

    @Column(name = "redeemed_at", nullable = false)
    private LocalDateTime redeemedAt;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "status",
            nullable = false,
            length = 20,
            columnDefinition = "varchar(20) not null"
    )
    private RedemptionStatus status = RedemptionStatus.ACTIVE;

    @Column(name = "reversed_at")
    private LocalDateTime reversedAt;

    protected OrderDiscountRedemption() {
    }

    public OrderDiscountRedemption(Long orderId, Long discountId, LocalDateTime redeemedAt) {
        this.orderId = orderId;
        this.discountId = discountId;
        this.redeemedAt = redeemedAt;
        this.status = RedemptionStatus.ACTIVE;
    }

    public Long getId() {
        return id;
    }

    public Long getOrderId() {
        return orderId;
    }

    public Long getDiscountId() {
        return discountId;
    }

    public LocalDateTime getRedeemedAt() {
        return redeemedAt;
    }

    public RedemptionStatus getStatus() {
        return status;
    }

    public void setStatus(RedemptionStatus status) {
        this.status = status;
    }

    public LocalDateTime getReversedAt() {
        return reversedAt;
    }

    public void setReversedAt(LocalDateTime reversedAt) {
        this.reversedAt = reversedAt;
    }
}
