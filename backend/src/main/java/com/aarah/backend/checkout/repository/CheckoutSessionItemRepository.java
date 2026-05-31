package com.aarah.backend.checkout.repository;

import com.aarah.backend.checkout.entity.CheckoutSessionItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CheckoutSessionItemRepository extends JpaRepository<CheckoutSessionItem, Long> {

    List<CheckoutSessionItem> findByCheckoutSessionId(Long checkoutSessionId);
}
