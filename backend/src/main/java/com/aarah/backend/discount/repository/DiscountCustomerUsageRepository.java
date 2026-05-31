package com.aarah.backend.discount.repository;

import com.aarah.backend.discount.entity.DiscountCustomerUsage;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DiscountCustomerUsageRepository extends JpaRepository<DiscountCustomerUsage, Long> {

    boolean existsByDiscount_IdAndUser_Id(Long discountId, Long userId);

    long countByDiscount_IdAndUser_Id(Long discountId, Long userId);

    void deleteByDiscount_IdAndUser_Id(Long discountId, Long userId);
}
