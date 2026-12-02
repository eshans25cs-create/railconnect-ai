package com.railconnectai.payments;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentWebhookRepository extends JpaRepository<PaymentWebhook, Long> {
    boolean existsByEventId(String eventId);
}
