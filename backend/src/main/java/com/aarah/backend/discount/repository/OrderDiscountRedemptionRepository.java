package com.aarah.backend.discount.repository;

import com.aarah.backend.discount.entity.OrderDiscountRedemption;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.sql.Timestamp;

public interface OrderDiscountRedemptionRepository extends JpaRepository<OrderDiscountRedemption, Long> {

    void deleteByOrderId(Long orderId);

    /**
     * Legacy rows: ensure NOT NULL / valid status before Hibernate loads entities.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE order_discount_redemptions
            SET status = 'ACTIVE'
            WHERE status IS NULL OR trim(status) = ''
            """, nativeQuery = true)
    int backfillBlankRedemptionStatuses();

    /**
     * Inserts exactly one ACTIVE row unless {@code order_id} already exists (PostgreSQL ON CONFLICT DO NOTHING).
     *
     * @return 1 if inserted, 0 if duplicate order (idempotent retry)
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            INSERT INTO order_discount_redemptions (order_id, discount_id, redeemed_at, status)
            VALUES (:orderId, :discountId, :ts, 'ACTIVE')
            ON CONFLICT (order_id) DO NOTHING
            """, nativeQuery = true)
    int insertIgnoreConflict(@Param("orderId") Long orderId,
                             @Param("discountId") Long discountId,
                             @Param("ts") Timestamp ts);

    /**
     * Idempotent reversal: marks ACTIVE → REVERSED at most once per order.
     *
     * @return 1 if an ACTIVE row existed and was updated to REVERSED; 0 if none (already reversed or never redeemed)
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE order_discount_redemptions
            SET status = 'REVERSED', reversed_at = :ts
            WHERE order_id = :orderId AND status = 'ACTIVE'
            """, nativeQuery = true)
    int markReversedIfActive(@Param("orderId") Long orderId, @Param("ts") Timestamp ts);

    /**
     * @return {@code true} iff {@link #markReversedIfActive(Long, Timestamp)} updated exactly one row
     */
    default boolean markReversedIfActiveChangedState(Long orderId, Timestamp ts) {
        return markReversedIfActive(orderId, ts) == 1;
    }

    @Query(value = """
            SELECT COUNT(*)
            FROM order_discount_redemptions r
            INNER JOIN orders o ON o.id = r.order_id
            WHERE o.user_id = :userId
              AND r.discount_id = :discountId
              AND r.status = 'ACTIVE'
            """, nativeQuery = true)
    long countActiveByUserIdAndDiscountId(@Param("userId") Long userId, @Param("discountId") Long discountId);

    @Query(value = """
            SELECT COUNT(*)
            FROM order_discount_redemptions r
            INNER JOIN orders o ON o.id = r.order_id
            WHERE o.user_id = :userId
              AND r.discount_id = :discountId
              AND r.order_id <> :excludeOrderId
              AND r.status = 'ACTIVE'
            """, nativeQuery = true)
    long countActiveByUserIdAndDiscountIdExcludingOrder(@Param("userId") Long userId,
                                                        @Param("discountId") Long discountId,
                                                        @Param("excludeOrderId") Long excludeOrderId);
}
