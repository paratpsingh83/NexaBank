-- V1__create_loans_table.sql
CREATE TABLE IF NOT EXISTS loans (
    id                  CHAR(36)        NOT NULL PRIMARY KEY,
    loan_number         VARCHAR(25)     NOT NULL UNIQUE,
    user_id             CHAR(36)        NOT NULL,
    account_id          CHAR(36)        NOT NULL,
    loan_type           ENUM('PERSONAL','HOME','CAR','EDUCATION','BUSINESS','GOLD') NOT NULL,
    principal_amount    DECIMAL(15,2)   NOT NULL,
    outstanding_amount  DECIMAL(15,2)   NOT NULL,
    interest_rate       DECIMAL(5,2)    NOT NULL,
    tenure_months       INT             NOT NULL,
    emi_amount          DECIMAL(15,2),
    disbursement_date   DATE,
    next_emi_date       DATE,
    maturity_date       DATE,
    emis_paid           INT             DEFAULT 0,
    purpose             VARCHAR(500),
    status              ENUM('PENDING','UNDER_REVIEW','APPROVED','REJECTED','DISBURSED','ACTIVE','CLOSED','DEFAULTED') NOT NULL DEFAULT 'PENDING',
    rejection_reason    VARCHAR(500),
    approved_by         CHAR(36),
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_id (user_id),
    INDEX idx_status (status),
    INDEX idx_loan_number (loan_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS loan_documents (
    id              CHAR(36)        NOT NULL PRIMARY KEY,
    loan_id         CHAR(36)        NOT NULL,
    doc_type        VARCHAR(50)     NOT NULL,
    s3_key          VARCHAR(500)    NOT NULL,
    uploaded_at     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (loan_id) REFERENCES loans(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
