package com.banking.account.dto;

import com.banking.account.entity.Account;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public class AccountDtos {

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class CreateAccountRequest {
        @NotNull
        private Account.AccountType accountType;
        private BigDecimal initialDeposit;
        private String branchName;
        private String nomineeName;
        private boolean isPrimary;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class AccountDto {
        private UUID id;
        private String accountNumber;
        private UUID userId;
        private Account.AccountType accountType;
        private Account.AccountStatus status;
        private BigDecimal balance;
        private BigDecimal availableBalance;
        private String currency;
        private String ifscCode;
        private String branchName;
        private boolean isPrimary;
        private BigDecimal interestRate;
        private LocalDateTime createdAt;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class BalanceDto {
        private String accountNumber;
        private BigDecimal balance;
        private BigDecimal availableBalance;
        private String currency;
        private LocalDateTime asOf;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class DebitCreditRequest {
        @NotNull private String accountNumber;
        @NotNull @DecimalMin("0.01") private BigDecimal amount;
        private String reference;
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
}
