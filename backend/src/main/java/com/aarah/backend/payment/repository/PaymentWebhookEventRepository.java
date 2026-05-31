package com.aarah.backend.payment.repository;

import com.aarah.backend.payment.entity.PaymentWebhookEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PaymentWebhookEventRepository extends JpaRepository<PaymentWebhookEvent, Long> {

    Optional<PaymentWebhookEvent> findByGatewayAndEventId(String gateway, String eventId);
}
