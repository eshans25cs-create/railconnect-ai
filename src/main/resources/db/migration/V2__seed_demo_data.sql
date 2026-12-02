-- RAILCONNECT AI - Initial Seed Data (Roles, System Settings, Demo Stations & Trains)

INSERT INTO roles (name, description) VALUES
('ROLE_PASSENGER', 'Standard registered railway passenger'),
('ROLE_SUPER_ADMIN', 'Full platform administrator'),
('ROLE_RAILWAY_ADMIN', 'Railway operations and schedule administrator'),
('ROLE_BOOKING_SUPPORT', 'Booking and refund support specialist'),
('ROLE_SECURITY_OFFICER', 'Authorized railway security and incident investigator'),
('ROLE_LUGGAGE_SUPPORT', 'Lost luggage recovery support staff'),
('ROLE_CUSTOMER_SUPPORT', 'General passenger customer support');

INSERT INTO system_settings (setting_key, setting_value, description) VALUES
('OPERATING_MODE', 'DEMO', 'Current platform operating mode (DEMO or PRODUCTION)'),
('DEMO_BANNER_TEXT', 'DEMO MODE: Simulated Indian Railways schedules, availability & sandbox UPI payments', 'Banner displayed in demo mode');

-- Sample Indian Railways Stations (Demo)
INSERT INTO stations (code, name, city, state, zone, latitude, longitude, is_demo) VALUES
('NDLS', 'New Delhi Railway Station', 'New Delhi', 'Delhi', 'NR', 28.642892, 77.219089, TRUE),
('CSMT', 'Chhatrapati Shivaji Maharaj Terminus', 'Mumbai', 'Maharashtra', 'CR', 18.939821, 72.835468, TRUE),
('MMCT', 'Mumbai Central', 'Mumbai', 'Maharashtra', 'WR', 18.969025, 72.819312, TRUE),
('HWH', 'Howrah Junction', 'Kolkata', 'West Bengal', 'ER', 22.583889, 88.342590, TRUE),
('MAS', 'Puratchi Thalaivar Dr. M.G. Ramachandran Central', 'Chennai', 'Tamil Nadu', 'SR', 13.082680, 80.275032, TRUE),
('SBC', 'KSR Bengaluru City Junction', 'Bengaluru', 'Karnataka', 'SWR', 12.978100, 77.569800, TRUE),
('HYB', 'Hyderabad Deccan Nampally', 'Hyderabad', 'Telangana', 'SCR', 17.392400, 78.467300, TRUE),
('SC', 'Secunderabad Junction', 'Secunderabad', 'Telangana', 'SCR', 17.434400, 78.501300, TRUE),
('BPL', 'Bhopal Junction', 'Bhopal', 'Madhya Pradesh', 'WCR', 23.267600, 77.413600, TRUE),
('PNBE', 'Patna Junction', 'Patna', 'Bihar', 'ECR', 25.603900, 85.137600, TRUE);

-- Sample Indian Railways Trains (Demo)
INSERT INTO trains (train_number, train_name, train_type, source_station_id, destination_station_id, departure_time, arrival_time, duration_minutes, distance_km, supported_classes, base_fare_sl, base_fare_3a, base_fare_2a, base_fare_1a, base_fare_cc, is_demo) VALUES
('12952', 'Mumbai Tejas Rajdhani Express', 'RAJDHANI',
    (SELECT id FROM stations WHERE code = 'NDLS'),
    (SELECT id FROM stations WHERE code = 'MMCT'),
    '16:55:00', '08:35:00', 940, 1386, '3A,2A,1A', NULL, 2150.00, 2980.00, 4950.00, NULL, TRUE),
('12724', 'Telangana Express', 'SUPERFAST',
    (SELECT id FROM stations WHERE code = 'NDLS'),
    (SELECT id FROM stations WHERE code = 'HYB'),
    '16:00:00', '17:00:00', 1500, 1677, 'SL,3A,2A,1A', 680.00, 1785.00, 2560.00, 4310.00, NULL, TRUE),
('20702', 'Secunderabad Vande Bharat Express', 'VANDE_BHARAT',
    (SELECT id FROM stations WHERE code = 'BPL'),
    (SELECT id FROM stations WHERE code = 'SC'),
    '07:00:00', '14:45:00', 465, 980, 'CC,EC', NULL, NULL, NULL, NULL, 1650.00, TRUE),
('12002', 'Rani Kamalapati Shatabdi Express', 'SHATABDI',
    (SELECT id FROM stations WHERE code = 'NDLS'),
    (SELECT id FROM stations WHERE code = 'BPL'),
    '06:00:00', '14:25:00', 505, 701, 'CC,EC', NULL, NULL, NULL, NULL, 1420.00, TRUE),
('12302', 'Howrah Rajdhani Express', 'RAJDHANI',
    (SELECT id FROM stations WHERE code = 'NDLS'),
    (SELECT id FROM stations WHERE code = 'HWH'),
    '16:50:00', '09:55:00', 1025, 1451, '3A,2A,1A', NULL, 2240.00, 3120.00, 5190.00, NULL, TRUE),
('12628', 'Karnataka Express', 'SUPERFAST',
    (SELECT id FROM stations WHERE code = 'NDLS'),
    (SELECT id FROM stations WHERE code = 'SBC'),
    '20:20:00', '12:00:00', 2380, 2409, 'SL,3A,2A,1A', 890.00, 2310.00, 3340.00, 5620.00, NULL, TRUE);

-- Sample Coach Layouts
INSERT INTO coach_layouts (layout_code, coach_class, total_berths, description, panoramic_media_key) VALUES
('LHB_3A_72', '3A', 72, 'LHB AC 3 Tier Standard 72-Berth Coach', 'coach-3a-pano'),
('LHB_2A_52', '2A', 52, 'LHB AC 2 Tier 52-Berth Coach', 'coach-2a-pano'),
('LHB_1A_24', '1A', 24, 'LHB AC First Class Coupe/Cabin Coach', 'coach-1a-pano'),
('LHB_SL_80', 'SL', 80, 'LHB Sleeper Class 80-Berth Coach', 'coach-sl-pano'),
('VB_CC_78', 'CC', 78, 'Vande Bharat AC Chair Car 78-Seat Coach', 'coach-cc-pano');
