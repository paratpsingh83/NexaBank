package com.banking.payment.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "payments", indexes = {
        @Index(name = "idx_pay_ref",    columnList = "payment_reference"),
        @Index(name = "idx_pay_user",   columnList = "user_id"),
        @Index(name = "idx_pay_status", columnList = "status")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "payment_reference", unique = true, nullable = false, length = 30)
    private String paymentReference;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "from_account_number", nullable = false, length = 16)
    private String fromAccountNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_type", nullable = false)
    private PaymentType paymentType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private PaymentStatus status;

    @Column(name = "amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(name = "currency", length = 3)
    private String currency = "INR";

    // UPI fields
    @Column(name = "upi_id", length = 50)
    private String upiId;

    // Card fields
    @Column(name = "masked_card_number", length = 19)
    private String maskedCardNumber;

    @Column(name = "card_type", length = 10)
    private String cardType; // DEBIT, CREDIT

    // Beneficiary fields (for NEFT/RTGS/IMPS)
    @Column(name = "beneficiary_name", length = 100)
    private String beneficiaryName;

    @Column(name = "beneficiary_account", length = 20)
    private String beneficiaryAccount;

    @Column(name = "beneficiary_ifsc", length = 11)
    private String beneficiaryIfsc;

    @Column(name = "description", length = 255)
    private String description;

    @Column(name = "gateway_reference", length = 100)
    private String gatewayReference; // External payment gateway txn ID

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    @Column(name = "fees", precision = 10, scale = 2)
    private BigDecimal fees = BigDecimal.ZERO;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public enum PaymentType { UPI, NEFT, RTGS, IMPS, CARD, WALLET, BILL_PAYMENT }
    public enum PaymentStatus { INITIATED, PROCESSING, SUCCESS, FAILED, REFUNDED, PENDING }
}
