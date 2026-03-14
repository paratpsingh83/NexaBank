-- V1__create_users_table.sql
CREATE TABLE IF NOT EXISTS users (
    id              CHAR(36)        NOT NULL PRIMARY KEY,
    first_name      VARCHAR(50)     NOT NULL,
    last_name       VARCHAR(50)     NOT NULL,
    email           VARCHAR(100)    NOT NULL UNIQUE,
    phone           VARCHAR(15)     NOT NULL UNIQUE,
    password_hash   VARCHAR(255)    NOT NULL,
    date_of_birth   DATE,
    pan_number      VARCHAR(10)     UNIQUE,
    aadhar_number   VARCHAR(12)     UNIQUE,
    address         VARCHAR(500),
    city            VARCHAR(100),
    state           VARCHAR(100),
    pincode         VARCHAR(10),
    role            ENUM('CUSTOMER','ADMIN','MANAGER','TELLER') NOT NULL DEFAULT 'CUSTOMER',
    status          ENUM('ACTIVE','INACTIVE','SUSPENDED','PENDING_VERIFICATION') NOT NULL DEFAULT 'ACTIVE',
    kyc_status      ENUM('PENDING','IN_PROGRESS','VERIFIED','REJECTED') DEFAULT 'PENDING',
    failed_login_attempts INT DEFAULT 0,
    locked_until    DATETIME,
    last_login      DATETIME,
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_email (email),
    INDEX idx_phone (phone),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Seed admin user (password: Admin@1234)
INSERT INTO users (id, first_name, last_name, email, phone, password_hash, role, status, kyc_status)
VALUES (
    UUID(),
    'Super', 'Admin',
    'admin@banking.com',
    '9999999999',
    '$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQyCKfGaZMRhCbJvz5t3S3v6G',
    'ADMIN', 'ACTIVE', 'VERIFIED'
);
