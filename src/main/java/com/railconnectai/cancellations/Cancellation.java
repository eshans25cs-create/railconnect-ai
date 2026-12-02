package com.railconnectai.cancellations;

import com.railconnectai.bookings.Booking;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "cancellations")
public class Cancellation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false, unique = true)
    private Booking booking;

    @Column(name = "cancellation_reference", nullable = false, unique = true, length = 40)
    private String cancellationReference;

    @Column(name = "cancellation_charge", nullable = false, precision = 12, scale = 2)
    private BigDecimal cancellationCharge;

    @Column(name = "refundable_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal refundableAmount;

    @Column(length = 255)
    private String reason;

    @Column(name = "cancelled_at", nullable = false, updatable = false)
    private Instant cancelledAt = Instant.now();

    protected Cancellation() {
    }

    public Cancellation(Booking booking, String cancellationReference,
                        BigDecimal cancellationCharge, BigDecimal refundableAmount, String reason) {
        this.booking = booking;
        this.cancellationReference = cancellationReference;
        this.cancellationCharge = cancellationCharge;
        this.refundableAmount = refundableAmount;
        this.reason = reason;
    }

    public Long getId() {
        return id;
    }

    public String getCancellationReference() {
        return cancellationReference;
    }

    public BigDecimal getCancellationCharge() {
        return cancellationCharge;
    }

    public BigDecimal getRefundableAmount() {
        return refundableAmount;
    }

    public Instant getCancelledAt() {
        return cancelledAt;
    }
}
