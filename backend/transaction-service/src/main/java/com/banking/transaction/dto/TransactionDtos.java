package com.banking.transaction.dto;

import com.banking.transaction.entity.Transaction;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class TransactionDtos {

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class FundTransferRequest {
        @NotBlank
        private String fromAccountNumber;

        @NotBlank
        private String toAccountNumber;

        @NotNull @DecimalMin("1.00")
        private BigDecimal amount;

        @Size(max = 255)
        private String description;

        @NotBlank
        private String transactionPin; // 4-6 digit PIN for authorization

        private String idempotencyKey; // client-generated, prevents duplicate txns
        private String channel;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class NeftRequest {
        @NotBlank private String fromAccountNumber;
        @NotBlank private String beneficiaryAccountNumber;
        @NotBlank private String beneficiaryIfsc;
        @NotBlank private String beneficiaryName;
        @NotNull @DecimalMin("1.00") private BigDecimal amount;
        private String description;
        private String idempotencyKey;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class TransactionDto {
        private UUID id;
        private String referenceNumber;
        private Transaction.TransactionType transactionType;
        private Transaction.TransactionStatus status;
        private String fromAccountNumber;
        private String toAccountNumber;
        private BigDecimal amount;
        private BigDecimal fees;
        private BigDecimal netAmount;
        private String currency;
        private String description;
        private String channel;
        private String failureReason;
        private LocalDateTime createdAt;
        private LocalDateTime completedAt;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class TransactionHistoryResponse {
        private List<TransactionDto> transactions;
        private int page;
        private int size;
        private long totalElements;
        private int totalPages;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class ApiResponse<T> {
        private boolean success;
        private String message;
        private T data;
        private LocalDateTime timestamp;

        public static <T> ApiResponse<T> success(String msg, T data) {
            return ApiResponse.<T>builder().success(true).message(msg).data(data)
                    .timestamp(LocalDateTime.now()).build();
        }
        public static <T> ApiResponse<T> error(String msg) {
            return ApiResponse.<T>builder().success(false).message(msg)
                    .timestamp(LocalDateTime.now()).build();
        }
    }
}
