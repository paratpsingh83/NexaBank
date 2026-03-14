package com.banking.statement.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "statements", indexes = {
        @Index(name = "idx_stmt_user",    columnList = "user_id"),
        @Index(name = "idx_stmt_account", columnList = "account_id"),
        @Index(name = "idx_stmt_month",   columnList = "statement_month")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Statement {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id",    nullable = false)
    private UUID userId;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(name = "account_number", nullable = false, length = 16)
    private String accountNumber;

    @Column(name = "statement_month", nullable = false)
    private LocalDate statementMonth; // First day of the month (e.g. 2024-03-01)

    @Column(name = "s3_key", nullable = false, length = 500)
    private String s3Key;

    @Column(name = "download_url", length = 1000)
    private String downloadUrl;   // Pre-signed URL (expires in 24h)

    @Column(name = "url_expires_at")
    private LocalDateTime urlExpiresAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private StatementStatus status;

    @Column(name = "error_message", length = 500)
    private String errorMessage;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    public enum StatementStatus { GENERATING, COMPLETED, FAILED }
}
