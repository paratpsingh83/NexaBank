package com.banking.transaction.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "transactions", indexes = {
        @Index(name = "idx_txn_ref",         columnList = "reference_number"),
        @Index(name = "idx_txn_from_acct",   columnList = "from_account_number"),
        @Index(name = "idx_txn_to_acct",     columnList = "to_account_number"),
        @Index(name = "idx_txn_user",        columnList = "initiated_by_user_id"),
        @Index(name = "idx_txn_created_at",  columnList = "created_at")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "reference_number", unique = true, nullable = false, length = 30)
    private String referenceNumber;

    @Column(name = "idempotency_key", unique = true, length = 64)
    private String idempotencyKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false)
    private TransactionType transactionType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private TransactionStatus status;

    @Column(name = "from_account_number", length = 16)
    private String fromAccountNumber;

    @Column(name = "to_account_number", length = 16)
    private String toAccountNumber;

    @Column(name = "amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(name = "currency", length = 3)
    private String currency = "INR";

    @Column(name = "description", length = 255)
    private String description;

    @Column(name = "initiated_by_user_id", nullable = false)
    private UUID initiatedByUserId;

    @Column(name = "channel", length = 20)
    private String channel; // NET_BANKING, MOBILE, ATM, BRANCH

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    @Column(name = "fees", precision = 10, scale = 2)
    private BigDecimal fees = BigDecimal.ZERO;

    @Column(name = "tax", precision = 10, scale = 2)
    private BigDecimal tax = BigDecimal.ZERO;

    @Column(name = "net_amount", precision = 15, scale = 2)
    private BigDecimal netAmount;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    public enum TransactionType {
        FUND_TRANSFER,   // Account to account within bank
        NEFT, RTGS, IMPS, UPI,
        CASH_DEPOSIT, CASH_WITHDRAWAL,
        EMI_DEBIT, INTEREST_CREDIT,
        REFUND, REVERSAL
    }

    public enum TransactionStatus {
        INITIATED, PROCESSING, COMPLETED, FAILED, REVERSED, PENDING_APPROVAL
    }
}
