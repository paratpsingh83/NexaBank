package com.banking.statement.dto;

import com.banking.statement.entity.Statement;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public class StatementDtos {

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class StatementRequestDto {
        private UUID accountId;
        private int year;
        private int month; // 1-12
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class StatementDto {
        private UUID id;
        private UUID accountId;
        private String accountNumber;
        private LocalDate statementMonth;
        private Statement.StatementStatus status;
        private String downloadUrl;
        private LocalDateTime urlExpiresAt;
        private LocalDateTime createdAt;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class ApiResponse<T> {
        private boolean success;
        private String message;
        private T data;
        private LocalDateTime timestamp;

        public static <T> ApiResponse<T> success(String msg, T data) {
            return ApiResponse.<T>builder().success(true).message(msg)
                    .data(data).timestamp(LocalDateTime.now()).build();
        }
        public static <T> ApiResponse<T> error(String msg) {
            return ApiResponse.<T>builder().success(false).message(msg)
                    .timestamp(LocalDateTime.now()).build();
        }
    }

    // Kafka event payload from transaction-service
    @Data @NoArgsConstructor @AllArgsConstructor
    public static class StatementGenerationEvent {
        private String eventType;   // MONTHLY_STATEMENT_REQUEST
        private String userId;
        private String accountId;
        private String accountNumber;
        private String accountHolderName;
        private String accountType;
        private String statementMonth; // "2024-03"
    }
}
