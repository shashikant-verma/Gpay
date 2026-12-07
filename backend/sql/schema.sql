-- FlowPay Sandbox Database Schema (MySQL 8.0+)
-- Run as root to create database and user:
--   CREATE DATABASE IF NOT EXISTS flowpay_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
--   CREATE USER IF NOT EXISTS 'flowpay_user'@'localhost' IDENTIFIED BY 'flowpay_pass';
--   GRANT ALL PRIVILEGES ON flowpay_db.* TO 'flowpay_user'@'localhost';
--   FLUSH PRIVILEGES;

USE flowpay_db;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    handle VARCHAR(50) UNIQUE NOT NULL COMMENT '@username@flowpay',
    phone_number VARCHAR(20) UNIQUE NOT NULL,
    name VARCHAR(100) NOT NULL,
    pin_hash VARCHAR(255) NOT NULL COMMENT 'Bcrypt hash of 4-digit PIN',
    balance DECIMAL(15, 2) NOT NULL DEFAULT 10000.00 COMMENT 'Sandbox balance in rupees',
    fcm_token VARCHAR(500) COMMENT 'Firebase Cloud Messaging device token',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT chk_users_balance_non_negative CHECK (balance >= 0),
    INDEX idx_handle (handle),
    INDEX idx_phone (phone_number),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS demo_transactions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    reference_id VARCHAR(50) UNIQUE NOT NULL COMMENT 'SIM-YYYYMMDD-XXXXXX format',
    sender_id BIGINT NOT NULL,
    recipient_id BIGINT NOT NULL,
    amount DECIMAL(15, 2) NOT NULL COMMENT 'Sandbox rupees',
    description VARCHAR(255),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    idempotency_key VARCHAR(255) COMMENT 'Deduplication key (UUID)',
    sender_balance_before DECIMAL(15, 2),
    sender_balance_after DECIMAL(15, 2),
    recipient_balance_before DECIMAL(15, 2),
    recipient_balance_after DECIMAL(15, 2),
    failure_reason VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_tx_sender FOREIGN KEY (sender_id) REFERENCES users(id),
    CONSTRAINT fk_tx_recipient FOREIGN KEY (recipient_id) REFERENCES users(id),
    CONSTRAINT uk_tx_sender_idempotency UNIQUE (sender_id, idempotency_key),
    INDEX idx_reference_id (reference_id),
    INDEX idx_sender_id (sender_id),
    INDEX idx_recipient_id (recipient_id),
    INDEX idx_created_at (created_at),
    INDEX idx_status (status),
    INDEX idx_ref_id_status (reference_id, status),
    INDEX idx_sender_created (sender_id, created_at DESC),
    INDEX idx_recipient_created (recipient_id, created_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS idempotency_keys (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    sender_id BIGINT NOT NULL,
    idempotency_key VARCHAR(255) NOT NULL COMMENT 'UUID (mobile client-generated)',
    response_body LONGTEXT NOT NULL COMMENT 'JSON response cached from first request',
    response_status_code INT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP NOT NULL COMMENT 'TTL: 24 hours from creation',

    CONSTRAINT fk_idempotency_sender FOREIGN KEY (sender_id) REFERENCES users(id),
    CONSTRAINT uk_idempotency_sender_key UNIQUE (sender_id, idempotency_key),
    INDEX idx_expires_at (expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Automatic cleanup event for expired idempotency keys (runs daily)
CREATE EVENT IF NOT EXISTS cleanup_idempotency_keys
ON SCHEDULE EVERY 1 DAY
DO
    DELETE FROM idempotency_keys WHERE expires_at < NOW();
