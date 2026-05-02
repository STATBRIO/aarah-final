package com.aarah.backend.discount.repository;

import com.aarah.backend.discount.entity.Discount;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Discount persistence.
 */
public interface DiscountRepository extends JpaRepository<Discount, Long> {

    Optional<Discount> findByCodeIgnoreCaseAndActiveIsTrue(String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Discount d where upper(d.code) = upper(:code) and d.active = true")
    Optional<Discount> findActiveByCodeForUpdate(@Param("code") String code);

    List<Discount> findByActiveIsTrue();

    boolean existsByCodeIgnoreCase(String code);

    /**
     * Atomically increments {@code usedCount} only while under {@code usageLimit}. Returns rows updated (0 or 1).
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Discount d
            set d.usedCount = coalesce(d.usedCount, 0) + 1
            where d.id = :id
              and (d.usageLimit is null or coalesce(d.usedCount, 0) < d.usageLimit)
            """)
    int incrementUsedCountIfUnderLimit(@Param("id") Long id);

    /**
     * Decrements {@code usedCount} when {@code > 0} (reversal on cancel/refund). Returns rows updated (0 or 1).
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE discounts d
            SET used_count = COALESCE(d.used_count, 0) - 1
            WHERE d.id = :id AND COALESCE(d.used_count, 0) > 0
            """, nativeQuery = true)
    int decrementUsedCountIfPositive(@Param("id") Long id);
}
