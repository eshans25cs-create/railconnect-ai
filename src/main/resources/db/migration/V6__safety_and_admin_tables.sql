-- RAILCONNECT AI - Phase 8 & 9: Safety Reporting, Evidence, Assignments & Admin Actions

CREATE TABLE lost_luggage_reports (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    complaint_reference VARCHAR(40) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    passenger_name VARCHAR(120) NOT NULL,
    contact_info VARCHAR(120) NOT NULL,
    train_number VARCHAR(16) NOT NULL,
    train_name VARCHAR(150),
    journey_date DATE NOT NULL,
    coach_number VARCHAR(12),
    berth_number VARCHAR(12),
    last_seen_station VARCHAR(120) NOT NULL,
    approximate_time VARCHAR(30),
    luggage_category VARCHAR(60) NOT NULL,
    luggage_color VARCHAR(40) NOT NULL,
    brand VARCHAR(60),
    description TEXT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED',
    staff_notes TEXT,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    INDEX idx_luggage_user (user_id),
    INDEX idx_luggage_status (status),
    CONSTRAINT fk_luggage_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE incident_reports (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    incident_reference VARCHAR(40) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    passenger_name VARCHAR(120) NOT NULL,
    contact_info VARCHAR(120) NOT NULL,
    category VARCHAR(40) NOT NULL,
    incident_date DATE NOT NULL,
    incident_time VARCHAR(30),
    train_number VARCHAR(16),
    train_name VARCHAR(150),
    coach_number VARCHAR(12),
    berth_number VARCHAR(12),
    station_name VARCHAR(120),
    location_description VARCHAR(255),
    incident_description TEXT NOT NULL,
    witness_info TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED',
    confidential_notes TEXT,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    INDEX idx_incident_user (user_id),
    INDEX idx_incident_status (status),
    CONSTRAINT fk_incident_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE evidence_files (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    report_type VARCHAR(20) NOT NULL,
    report_id BIGINT NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    storage_key VARCHAR(255) NOT NULL UNIQUE,
    uploaded_by_user_id BIGINT NOT NULL,
    uploaded_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX idx_evidence_report (report_type, report_id),
    CONSTRAINT fk_evidence_user FOREIGN KEY (uploaded_by_user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE complaint_assignments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    report_type VARCHAR(20) NOT NULL,
    report_id BIGINT NOT NULL,
    assigned_to_user_id BIGINT NOT NULL,
    assigned_by_user_id BIGINT NOT NULL,
    assigned_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_ca_assignee FOREIGN KEY (assigned_to_user_id) REFERENCES users (id),
    CONSTRAINT fk_ca_assigner FOREIGN KEY (assigned_by_user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE complaint_updates (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    report_type VARCHAR(20) NOT NULL,
    report_id BIGINT NOT NULL,
    updated_by_user_id BIGINT NOT NULL,
    new_status VARCHAR(30) NOT NULL,
    note TEXT,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_cu_user FOREIGN KEY (updated_by_user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE admin_actions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    admin_user_id BIGINT NOT NULL,
    action_type VARCHAR(60) NOT NULL,
    target_entity VARCHAR(60) NOT NULL,
    target_id VARCHAR(60) NOT NULL,
    summary TEXT,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_aa_admin FOREIGN KEY (admin_user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
