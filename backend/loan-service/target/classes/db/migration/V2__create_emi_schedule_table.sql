CREATE TABLE IF NOT EXISTS emi_schedule (
    id                  VARCHAR(36)     NOT NULL PRIMARY KEY,
    loan_id             VARCHAR(36)     NOT NULL,
    installment_number  INT             NOT NULL,
    due_date            DATE            NOT NULL,
    emi_amount          DECIMAL(12,2)   NOT NULL,
    principal_component DECIMAL(12,2)   NOT NULL,
    interest_component  DECIMAL(12,2)   NOT NULL,
    outstanding_after   DECIMAL(15,2)   NOT NULL,
    status              ENUM('PENDING','PAID','OVERDUE','WAIVED') NOT NULL DEFAULT 'PENDING',
    paid_on             DATETIME,
    transaction_reference VARCHAR(30),

    CONSTRAINT fk_emi_loan FOREIGN KEY (loan_id) REFERENCES loans(id) ON DELETE CASCADE,
    INDEX idx_emi_loan       (loan_id),
    INDEX idx_emi_due_date   (due_date),
    INDEX idx_emi_status     (status),
    UNIQUE KEY uq_loan_installment (loan_id, installment_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
