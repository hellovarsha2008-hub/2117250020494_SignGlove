-- ====================================================================
-- SignGlove Database Schema (MySQL 8.x)
-- ====================================================================

CREATE DATABASE IF NOT EXISTS `signglove_db`
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE `signglove_db`;

-- 1. Users Table
CREATE TABLE IF NOT EXISTS `users` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `username` VARCHAR(50) NOT NULL UNIQUE,
    `email` VARCHAR(100) NOT NULL UNIQUE,
    `password_hash` VARCHAR(255) NOT NULL,
    `full_name` VARCHAR(100),
    `role` VARCHAR(20) NOT NULL DEFAULT 'ROLE_USER',
    `enabled` BOOLEAN NOT NULL DEFAULT TRUE,
    `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    `updated_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX `idx_users_username` (`username`),
    INDEX `idx_users_email` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. User Settings Table
CREATE TABLE IF NOT EXISTS `user_settings` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL UNIQUE,
    `language` VARCHAR(10) NOT NULL DEFAULT 'en-US',
    `speech_voice` VARCHAR(50) DEFAULT 'default',
    `speech_pitch` DECIMAL(3, 2) DEFAULT 1.0,
    `speech_rate` DECIMAL(3, 2) DEFAULT 1.0,
    `recognition_mode` ENUM('SOFTWARE', 'EDGE_AI') NOT NULL DEFAULT 'SOFTWARE',
    `confidence_threshold` DECIMAL(3, 2) DEFAULT 0.75,
    `device_id` VARCHAR(50) DEFAULT 'ESP32_GLOVE_01',
    `device_ip` VARCHAR(50) DEFAULT '192.168.1.100',
    `device_port` INT DEFAULT 8080,
    `record_debug_sensor_data` BOOLEAN NOT NULL DEFAULT FALSE,
    `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    `updated_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT `fk_user_settings_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Gestures Table (Pre-seeded with initial vocabulary)
CREATE TABLE IF NOT EXISTS `gestures` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `gesture_code` VARCHAR(50) NOT NULL UNIQUE,
    `display_label` VARCHAR(100) NOT NULL,
    `description` TEXT,
    `category` VARCHAR(50) DEFAULT 'GENERAL',
    `icon_name` VARCHAR(50) DEFAULT 'hand',
    `flex_thumb_expected` DECIMAL(4, 3) DEFAULT 0.0,
    `flex_index_expected` DECIMAL(4, 3) DEFAULT 0.0,
    `flex_middle_expected` DECIMAL(4, 3) DEFAULT 0.0,
    `flex_ring_expected` DECIMAL(4, 3) DEFAULT 0.0,
    `flex_little_expected` DECIMAL(4, 3) DEFAULT 0.0,
    `accel_x_expected` DECIMAL(5, 3) DEFAULT 0.0,
    `accel_y_expected` DECIMAL(5, 3) DEFAULT 0.0,
    `accel_z_expected` DECIMAL(5, 3) DEFAULT 0.0,
    `tolerance` DECIMAL(4, 3) DEFAULT 0.20,
    `active` BOOLEAN NOT NULL DEFAULT TRUE,
    `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_gestures_code` (`gesture_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Translation History Table
CREATE TABLE IF NOT EXISTS `translation_history` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL,
    `word_or_sentence` TEXT NOT NULL,
    `entry_type` ENUM('WORD', 'SENTENCE') NOT NULL DEFAULT 'WORD',
    `confidence` DECIMAL(4, 3) NOT NULL,
    `input_source` ENUM('SIMULATED', 'HARDWARE') NOT NULL,
    `recognition_mode` ENUM('SOFTWARE', 'EDGE_AI') NOT NULL,
    `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_trans_history_user` (`user_id`),
    INDEX `idx_trans_history_created_at` (`created_at`),
    CONSTRAINT `fk_translation_history_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. Sensor Records Table (Optional debug/dataset capture toggle)
CREATE TABLE IF NOT EXISTS `sensor_records` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT,
    `device_id` VARCHAR(50) NOT NULL,
    `input_source` ENUM('SIMULATED', 'HARDWARE') NOT NULL,
    `flex_thumb` DECIMAL(5, 4) NOT NULL,
    `flex_index` DECIMAL(5, 4) NOT NULL,
    `flex_middle` DECIMAL(5, 4) NOT NULL,
    `flex_ring` DECIMAL(5, 4) NOT NULL,
    `flex_little` DECIMAL(5, 4) NOT NULL,
    `accel_x` DECIMAL(6, 4) NOT NULL,
    `accel_y` DECIMAL(6, 4) NOT NULL,
    `accel_z` DECIMAL(6, 4) NOT NULL,
    `gyro_x` DECIMAL(7, 4) NOT NULL,
    `gyro_y` DECIMAL(7, 4) NOT NULL,
    `gyro_z` DECIMAL(7, 4) NOT NULL,
    `labeled_gesture` VARCHAR(50),
    `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_sensor_device` (`device_id`),
    INDEX `idx_sensor_label` (`labeled_gesture`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. Practice Records Table (For Learning Mode)
CREATE TABLE IF NOT EXISTS `practice_records` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL,
    `gesture_id` BIGINT NOT NULL,
    `is_successful` BOOLEAN NOT NULL,
    `score` DECIMAL(5, 2) NOT NULL,
    `attempt_duration_ms` BIGINT DEFAULT 0,
    `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_practice_user` (`user_id`),
    INDEX `idx_practice_gesture` (`gesture_id`),
    CONSTRAINT `fk_practice_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_practice_gesture` FOREIGN KEY (`gesture_id`) REFERENCES `gestures` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------------------
-- Seed Initial Gestures
-- --------------------------------------------------------------------
INSERT INTO `gestures` 
(`gesture_code`, `display_label`, `description`, `category`, `icon_name`, `flex_thumb_expected`, `flex_index_expected`, `flex_middle_expected`, `flex_ring_expected`, `flex_little_expected`, `accel_x_expected`, `accel_y_expected`, `accel_z_expected`)
VALUES
('HELLO', 'Hello', 'Open palm facing forward with slight wave motion', 'GREETING', 'hand-wave', 0.10, 0.10, 0.10, 0.10, 0.10, 0.05, 0.95, 0.20),
('HELP', 'Help', 'Closed fist thumb upright, tap resting hand', 'EMERGENCY', 'hand-holding-medical', 0.10, 0.90, 0.90, 0.90, 0.90, 0.00, 0.90, 0.35),
('WATER', 'Water', 'Three middle fingers straight up forming W, thumb and pinky tucked', 'ESSENTIAL', 'faucet', 0.85, 0.10, 0.10, 0.10, 0.85, 0.00, 0.98, 0.10),
('THANK_YOU', 'Thank You', 'Flat hand starting from chin moving forward', 'POLITE', 'smile', 0.10, 0.10, 0.10, 0.10, 0.10, 0.45, 0.70, -0.40),
('YES', 'Yes', 'Closed fist nodding vertically up and down', 'COMMON', 'thumbs-up', 0.85, 0.85, 0.85, 0.85, 0.85, 0.00, 0.60, 0.75),
('NO', 'No', 'Index and middle finger snap down onto thumb', 'COMMON', 'hand-back-fist', 0.20, 0.80, 0.80, 0.10, 0.10, 0.10, 0.90, 0.30),
('STOP', 'Stop', 'Open palm extended firmly outward, fingers straight', 'COMMAND', 'hand-fist', 0.10, 0.10, 0.10, 0.10, 0.10, 0.00, 0.10, 0.98),
('GOODBYE', 'Goodbye', 'Open hand upright with horizontal waving motion', 'GREETING', 'hand', 0.15, 0.15, 0.15, 0.15, 0.15, 0.05, 0.85, 0.40)
ON DUPLICATE KEY UPDATE `display_label` = VALUES(`display_label`);
