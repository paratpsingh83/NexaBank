-- V1__create_accounts_table.sql
CREATE TABLE IF NOT EXISTS accounts (
    id              CHAR(36)        NOT NULL PRIMARY KEY,
    account_number  VARCHAR(20)     NOT NULL UNIQUE,
    user_id         CHAR(36)        NOT NULL,
    account_type    ENUM('SAVINGS','CURRENT','FIXED_DEPOSIT','RECURRING') NOT NULL,
    balance         DECIMAL(15,2)   NOT NULL DEFAULT 0.00,
    available_balance DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    currency        VARCHAR(3)      NOT NULL DEFAULT 'INR',
    status          ENUM('ACTIVE','INACTIVE','FROZEN','CLOSED') NOT NULL DEFAULT 'ACTIVE',
    branch_code     VARCHAR(20),
    ifsc_code       VARCHAR(11),
    interest_rate   DECIMAL(5,2)    DEFAULT 3.50,
    minimum_balance DECIMAL(10,2)   DEFAULT 1000.00,
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_id (user_id),
    INDEX idx_account_number (account_number),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS account_nominees (
    id              CHAR(36)        NOT NULL PRIMARY KEY,
    account_id      CHAR(36)        NOT NULL,
    name            VARCHAR(100)    NOT NULL,
    relationship    VARCHAR(50)     NOT NULL,
    date_of_birth   DATE,
    phone           VARCHAR(15),
    share_percent   DECIMAL(5,2)    NOT NULL DEFAULT 100.00,
    FOREIGN KEY (account_id) REFERENCES accounts(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
