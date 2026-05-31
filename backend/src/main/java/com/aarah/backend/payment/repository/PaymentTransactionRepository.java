package com.aarah.backend.payment.repository;

import com.aarah.backend.payment.entity.PaymentTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {

    Optional<PaymentTransaction> findTopByMerchantTxnIdOrderByCreatedAtDesc(String merchantTxnId);

    Optional<PaymentTransaction> findByGatewayTransactionId(String gatewayTransactionId);

    Optional<PaymentTransaction> findByMerchantUniqueId(String merchantUniqueId);

    @Query("""
            SELECT t FROM PaymentTransaction t
            WHERE t.confirmedAt IS NULL
              AND t.status IN ('INITIATED', 'PENDING')
              AND t.updatedAt < :cutoff
              AND t.reconciliationAttempts < :maxAttempts
            ORDER BY t.updatedAt ASC
            """)
    List<PaymentTransaction> findStaleForReconciliation(
            @Param("cutoff") LocalDateTime cutoff,
            @Param("maxAttempts") int maxAttempts);
}
