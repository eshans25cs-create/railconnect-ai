-- RAILCONNECT AI - Phase 4: Availability Snapshots

CREATE TABLE availability_snapshots (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    train_id BIGINT NOT NULL,
    journey_date DATE NOT NULL,
    travel_class VARCHAR(20) NOT NULL,
    available_berths INT NOT NULL DEFAULT 0,
    rac_count INT NOT NULL DEFAULT 0,
    waiting_list_count INT NOT NULL DEFAULT 0,
    status_label VARCHAR(60) NOT NULL,
    fare DECIMAL(10, 2) NOT NULL,
    is_demo BOOLEAN NOT NULL DEFAULT TRUE,
    fetched_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX idx_avail_train_date (train_id, journey_date, travel_class),
    CONSTRAINT fk_avail_train FOREIGN KEY (train_id) REFERENCES trains (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
