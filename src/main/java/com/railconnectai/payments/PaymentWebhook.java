package com.railconnectai.payments;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "payment_webhooks")
public class PaymentWebhook {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, unique = true, length = 120)
    private String eventId;

    @Column(name = "payment_reference", nullable = false, length = 64)
    private String paymentReference;

    @Column(name = "event_type", nullable = false, length = 50)
    private String eventType;

    @Column(name = "signature_valid", nullable = false)
    private boolean signatureValid;

    @Column(columnDefinition = "TEXT")
    private String payload;

    @Column(name = "processed_at", nullable = false, updatable = false)
    private Instant processedAt = Instant.now();

    protected PaymentWebhook() {
    }

    public PaymentWebhook(String eventId, String paymentReference, String eventType,
                          boolean signatureValid, String payload) {
        this.eventId = eventId;
        this.paymentReference = paymentReference;
        this.eventType = eventType;
        this.signatureValid = signatureValid;
        this.payload = payload;
    }
}
