package com.railconnectai.bookings;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "booking_attempts")
public class BookingAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @Column(name = "attempt_status", nullable = false, length = 40)
    private String attemptStatus;

    @Column(name = "provider_reference", length = 100)
    private String providerReference;

    @Column(name = "failure_reason", length = 255)
    private String failureReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected BookingAttempt() {
    }

    public BookingAttempt(Booking booking, String attemptStatus, String providerReference, String failureReason) {
        this.booking = booking;
        this.attemptStatus = attemptStatus;
        this.providerReference = providerReference;
        this.failureReason = failureReason;
    }
}
