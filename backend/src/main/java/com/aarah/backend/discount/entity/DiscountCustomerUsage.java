package com.aarah.backend.discount.entity;

import com.aarah.backend.user.entity.User;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Tracks one authenticated customer's redemption when {@code oncePerCustomer} is set on a discount.
 */
@Entity
@Table(name = "discount_customer_usage",
        uniqueConstraints = @UniqueConstraint(name = "uk_discount_customer_usage", columnNames = {"discount_id", "user_id"}))
public class DiscountCustomerUsage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "discount_id", nullable = false)
    private Discount discount;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "redeemed_at", nullable = false)
    private LocalDateTime redeemedAt;

    protected DiscountCustomerUsage() {
    }

    public DiscountCustomerUsage(Discount discount, User user) {
        this.discount = discount;
        this.user = user;
    }

    @PrePersist
    void prePersist() {
        if (redeemedAt == null) {
            redeemedAt = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public Discount getDiscount() {
        return discount;
    }

    public User getUser() {
        return user;
    }

    public LocalDateTime getRedeemedAt() {
        return redeemedAt;
    }
}
