package com.banking.payment.dto;

import com.banking.payment.entity.Payment;
import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public class PaymentDtos {

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class UpiPaymentRequest {
        @NotBlank private String fromAccountNumber;
        @NotBlank @Pattern(regexp = ".+@.+", message = "Invalid UPI ID")
        private String upiId;
        @NotNull @DecimalMin("1.00") private BigDecimal amount;
        private String description;
        private String idempotencyKey;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class CardPaymentRequest {
        @NotBlank private String fromAccountNumber;
        @NotBlank @Size(min = 16, max = 16) private String cardNumber;
        @NotBlank private String cardType;
        @NotNull @DecimalMin("1.00") private BigDecimal amount;
        @NotBlank private String merchantName;
        private String description;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class BillPaymentRequest {
        @NotBlank private String fromAccountNumber;
        @NotBlank private String billerId;
        @NotBlank private String consumerNumber;
        @NotNull @DecimalMin("1.00") private BigDecimal amount;
        private String description;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class PaymentDto {
        private UUID id;
        private String paymentReference;
        private Payment.PaymentType paymentType;
        private Payment.PaymentStatus status;
        private String fromAccountNumber;
        private BigDecimal amount;
        private BigDecimal fees;
        private String currency;
        private String upiId;
        private String maskedCardNumber;
        private String beneficiaryName;
        private String description;
        private String failureReason;
        private LocalDateTime createdAt;
        private LocalDateTime completedAt;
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
