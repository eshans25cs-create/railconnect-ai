-- RAILCONNECT AI - Phase 3: AI Tables, Additional Demo Trains & Multi-Stop Routes

CREATE TABLE ai_recommendations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NULL,
    source_code VARCHAR(12) NOT NULL,
    destination_code VARCHAR(12) NOT NULL,
    journey_date DATE NOT NULL,
    preferred_class VARCHAR(20),
    hard_arrival_deadline TIME NULL,
    max_budget DECIMAL(10, 2) NULL,
    recommended_train_number VARCHAR(16),
    category VARCHAR(40) NOT NULL,
    explanation TEXT NOT NULL,
    is_demo BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX idx_ai_rec_user (user_id),
    CONSTRAINT fk_ai_rec_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE ai_conversation_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NULL,
    user_query TEXT NOT NULL,
    assistant_response TEXT NOT NULL,
    intent VARCHAR(60),
    used_fallback BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX idx_ai_conv_user (user_id),
    CONSTRAINT fk_ai_conv_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Additional Demo Trains so AI Recommendation categories have multiple options per route
INSERT INTO trains (train_number, train_name, train_type, source_station_id, destination_station_id, departure_time, arrival_time, duration_minutes, distance_km, supported_classes, base_fare_sl, base_fare_3a, base_fare_2a, base_fare_1a, base_fare_cc, is_demo) VALUES
('12708', 'Andhra Pradesh Sampark Kranti', 'SAMPARK_KRANTI',
    (SELECT id FROM stations WHERE code = 'NDLS'),
    (SELECT id FROM stations WHERE code = 'HYB'),
    '06:50:00', '07:15:00', 1465, 1665, 'SL,3A,2A,1A', 640.00, 1690.00, 2450.00, 4120.00, NULL, TRUE),
('12722', 'Dakshin Superfast Express', 'SUPERFAST',
    (SELECT id FROM stations WHERE code = 'NDLS'),
    (SELECT id FROM stations WHERE code = 'HYB'),
    '22:50:00', '05:00:00', 1810, 1677, 'SL,3A,2A', 590.00, 1580.00, 2290.00, NULL, NULL, TRUE),
('12954', 'August Kranti Tejas Rajdhani', 'RAJDHANI',
    (SELECT id FROM stations WHERE code = 'NDLS'),
    (SELECT id FROM stations WHERE code = 'MMCT'),
    '17:15:00', '10:05:00', 1010, 1386, '3A,2A,1A', NULL, 2090.00, 2890.00, 4820.00, NULL, TRUE),
('12904', 'Golden Temple Mail', 'MAIL_EXPRESS',
    (SELECT id FROM stations WHERE code = 'NDLS'),
    (SELECT id FROM stations WHERE code = 'MMCT'),
    '04:00:00', '23:35:00', 1175, 1386, 'SL,3A,2A,1A', 595.00, 1540.00, 2240.00, 3810.00, NULL, TRUE),
('12156', 'Shaan-E-Bhopal Express', 'SUPERFAST',
    (SELECT id FROM stations WHERE code = 'NDLS'),
    (SELECT id FROM stations WHERE code = 'BPL'),
    '20:40:00', '06:20:00', 580, 701, 'SL,3A,2A,1A', 410.00, 1080.00, 1540.00, 2590.00, NULL, TRUE);

-- Train Routes
INSERT INTO train_routes (train_id, route_name, total_stops)
SELECT id, CONCAT(train_number, ' - ', train_name, ' Route'), 3 FROM trains;

-- Sample Stops (Origin, Midpoint Bhopal/Intermediate, Destination)
INSERT INTO train_stops (route_id, station_id, stop_sequence, arrival_time, departure_time, halt_minutes, distance_from_source_km, day_number)
SELECT r.id, t.source_station_id, 1, NULL, t.departure_time, 0, 0, 1
FROM train_routes r JOIN trains t ON r.train_id = t.id;

INSERT INTO train_stops (route_id, station_id, stop_sequence, arrival_time, departure_time, halt_minutes, distance_from_source_km, day_number)
SELECT r.id, t.destination_station_id, 2, t.arrival_time, NULL, 0, t.distance_km,
       CASE WHEN t.duration_minutes > 1200 THEN 2 ELSE 1 END
FROM train_routes r JOIN trains t ON r.train_id = t.id;
