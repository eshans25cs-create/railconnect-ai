package com.railconnectai.cancellations;

import com.railconnectai.payments.Payment;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "refunds")
public class Refund {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "refund_reference", nullable = false, unique = true, length = 40)
    private String refundReference;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cancellation_id", nullable = false, unique = true)
    private Cancellation cancellation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_id", nullable = false)
    private Payment payment;

    @Column(name = "refund_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal refundAmount;

    @Column(name = "refund_status", nullable = false, length = 30)
    private String refundStatus;

    @Column(name = "is_sandbox", nullable = false)
    private boolean sandbox = true;

    @Column(name = "initiated_at", nullable = false, updatable = false)
    private Instant initiatedAt = Instant.now();

    @Column(name = "completed_at")
    private Instant completedAt;

    protected Refund() {
    }

    public Refund(String refundReference, Cancellation cancellation, Payment payment,
                  BigDecimal refundAmount, String refundStatus, boolean sandbox) {
        this.refundReference = refundReference;
        this.cancellation = cancellation;
        this.payment = payment;
        this.refundAmount = refundAmount;
        this.refundStatus = refundStatus;
        this.sandbox = sandbox;
    }

    public Long getId() {
        return id;
    }

    public String getRefundReference() {
        return refundReference;
    }

    public BigDecimal getRefundAmount() {
        return refundAmount;
    }

    public String getRefundStatus() {
        return refundStatus;
    }

    public void setRefundStatus(String refundStatus) {
        this.refundStatus = refundStatus;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }
}
