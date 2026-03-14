package com.banking.loan.dto;

import com.banking.loan.entity.EmiSchedule;
import com.banking.loan.entity.Loan;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class LoanDtos {

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class LoanApplicationRequest {
        @NotNull
        private Loan.LoanType loanType;

        @NotNull @DecimalMin("10000.00")
        private BigDecimal principalAmount;

        @NotNull @DecimalMin("1.0") @DecimalMax("36.0")
        private BigDecimal interestRate; // annual %

        @NotNull @Min(3) @Max(360)
        private Integer tenureMonths;

        @NotBlank
        private String accountNumber;

        @Min(1) @Max(28)
        private Integer emiDay;

        @Size(max = 500)
        private String purpose;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class LoanDto {
        private UUID id;
        private String loanNumber;
        private UUID userId;
        private String accountNumber;
        private Loan.LoanType loanType;
        private Loan.LoanStatus status;
        private BigDecimal principalAmount;
        private BigDecimal outstandingBalance;
        private BigDecimal interestRate;
        private Integer tenureMonths;
        private BigDecimal emiAmount;
        private Integer emiDay;
        private Integer emisPaid;
        private String purpose;
        private LocalDateTime disbursedAt;
        private LocalDateTime createdAt;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class EmiCalculationResult {
        private BigDecimal principalAmount;
        private BigDecimal interestRate;
        private Integer tenureMonths;
        private BigDecimal monthlyEmi;
        private BigDecimal totalPayable;
        private BigDecimal totalInterest;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class EmiPaymentResult {
        private String loanNumber;
        private Integer installmentNumber;
        private BigDecimal amountPaid;
        private BigDecimal outstandingBalance;
        private boolean loanClosed;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class LoanScheduleDto {
        private String loanNumber;
        private BigDecimal emiAmount;
        private Integer tenure;
        private Integer emisPaid;
        private BigDecimal outstandingBalance;
        private List<EmiScheduleItemDto> schedule;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class EmiScheduleItemDto {
        private Integer installmentNumber;
        private LocalDate dueDate;
        private BigDecimal emiAmount;
        private BigDecimal principalComponent;
        private BigDecimal interestComponent;
        private BigDecimal outstandingAfter;
        private EmiSchedule.EmiStatus status;
        private LocalDateTime paidOn;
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
