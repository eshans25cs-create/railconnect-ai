-- RAILCONNECT AI - Phase 6 & 7 Foundation Tables

CREATE TABLE booking_attempts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_id BIGINT NOT NULL,
    attempt_status VARCHAR(40) NOT NULL,
    provider_reference VARCHAR(100),
    failure_reason VARCHAR(255),
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_ba_booking FOREIGN KEY (booking_id) REFERENCES bookings (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE payment_webhooks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id VARCHAR(120) NOT NULL UNIQUE,
    payment_reference VARCHAR(64) NOT NULL,
    event_type VARCHAR(50) NOT NULL,
    signature_valid BOOLEAN NOT NULL DEFAULT FALSE,
    payload TEXT,
    processed_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE tickets (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ticket_number VARCHAR(40) NOT NULL UNIQUE,
    booking_id BIGINT NOT NULL UNIQUE,
    pnr_number VARCHAR(20) NOT NULL,
    ticket_content TEXT NOT NULL,
    is_demo BOOLEAN NOT NULL DEFAULT TRUE,
    issued_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_tickets_booking FOREIGN KEY (booking_id) REFERENCES bookings (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE cancellations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_id BIGINT NOT NULL UNIQUE,
    cancellation_reference VARCHAR(40) NOT NULL UNIQUE,
    cancellation_charge DECIMAL(12, 2) NOT NULL,
    refundable_amount DECIMAL(12, 2) NOT NULL,
    reason VARCHAR(255),
    cancelled_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_cancellations_booking FOREIGN KEY (booking_id) REFERENCES bookings (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE refunds (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    refund_reference VARCHAR(40) NOT NULL UNIQUE,
    cancellation_id BIGINT NOT NULL UNIQUE,
    payment_id BIGINT NOT NULL,
    refund_amount DECIMAL(12, 2) NOT NULL,
    refund_status VARCHAR(30) NOT NULL,
    is_sandbox BOOLEAN NOT NULL DEFAULT TRUE,
    initiated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    completed_at TIMESTAMP(6) NULL,
    CONSTRAINT fk_refunds_cancellation FOREIGN KEY (cancellation_id) REFERENCES cancellations (id),
    CONSTRAINT fk_refunds_payment FOREIGN KEY (payment_id) REFERENCES payments (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
