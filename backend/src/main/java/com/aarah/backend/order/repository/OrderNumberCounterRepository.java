package com.aarah.backend.order.repository;

import com.aarah.backend.order.entity.OrderNumberCounter;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface OrderNumberCounterRepository extends JpaRepository<OrderNumberCounter, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM OrderNumberCounter c WHERE c.counterKey = :key")
    Optional<OrderNumberCounter> findByCounterKeyForUpdate(@Param("key") String key);
}
