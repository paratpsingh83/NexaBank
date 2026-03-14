CREATE TABLE IF NOT EXISTS statements (
    id               VARCHAR(36)   NOT NULL PRIMARY KEY,
    user_id          VARCHAR(36)   NOT NULL,
    account_id       VARCHAR(36)   NOT NULL,
    account_number   VARCHAR(16)   NOT NULL,
    statement_month  DATE          NOT NULL,
    s3_key           VARCHAR(500),
    download_url     VARCHAR(1000),
    url_expires_at   DATETIME,
    status           ENUM('GENERATING','COMPLETED','FAILED') NOT NULL DEFAULT 'GENERATING',
    error_message    VARCHAR(500),
    created_at       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,

    UNIQUE KEY uq_account_month (account_id, statement_month),
    INDEX idx_stmt_user    (user_id),
    INDEX idx_stmt_account (account_id),
    INDEX idx_stmt_month   (statement_month)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
