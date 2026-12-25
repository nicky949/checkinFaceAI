-- ============================================================================
-- DATABASE SCHEMA: AI FACE RECOGNITION ATTENDANCE SYSTEM
-- Database: checkin_face_db (MySQL 8.0+, InnoDB, utf8mb4_unicode_ci)
-- ============================================================================

CREATE DATABASE IF NOT EXISTS checkin_face_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE checkin_face_db;

-- 1. Bảng người dùng (users)
CREATE TABLE IF NOT EXISTS users (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_code VARCHAR(16) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_users_user_code (user_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Bảng lưu vector khuôn mặt 512 chiều (face_embeddings)
CREATE TABLE IF NOT EXISTS face_embeddings (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id BIGINT UNSIGNED NOT NULL,
    embedding_json JSON NOT NULL,
    source_type ENUM('ENROLL', 'APPEND') NOT NULL DEFAULT 'ENROLL',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_face_embeddings_user_id (user_id),
    CONSTRAINT fk_face_embeddings_user
        FOREIGN KEY (user_id) REFERENCES users (id)
        ON DELETE CASCADE
        ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Bảng lịch sử điểm danh Check-in / Check-out (attendance_logs)
CREATE TABLE IF NOT EXISTS attendance_logs (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id BIGINT UNSIGNED NOT NULL,
    action ENUM('CHECK_IN', 'CHECK_OUT') NOT NULL,
    sim_score DECIMAL(6, 4) NOT NULL,
    liveness_score DECIMAL(6, 4) NULL DEFAULT NULL,
    logged_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_attendance_user_time (user_id, logged_at),
    CONSTRAINT fk_attendance_logs_user
        FOREIGN KEY (user_id) REFERENCES users (id)
        ON DELETE RESTRICT
        ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;