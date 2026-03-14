package com.banking.transaction.config;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

// Calls account-service via Eureka load balancing
@FeignClient(name = "account-service", fallback = AccountServiceClient.AccountServiceFallback.class)
public interface AccountServiceClient {

    @PostMapping("/internal/accounts/debit")
    void debit(@RequestParam String accountNumber,
               @RequestParam BigDecimal amount,
               @RequestParam String reference);

    @PostMapping("/internal/accounts/credit")
    void credit(@RequestParam String accountNumber,
                @RequestParam BigDecimal amount,
                @RequestParam String reference);

    @GetMapping("/internal/accounts/validate")
    AccountValidationResponse validate(@RequestParam String accountNumber);

    @lombok.Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    class AccountValidationResponse {
        private boolean valid;
        private boolean active;
        private String currency;
        private java.math.BigDecimal availableBalance;
    }

    @Slf4j
    @org.springframework.stereotype.Component
    class AccountServiceFallback implements AccountServiceClient {
        @Override
        public void debit(String accountNumber, BigDecimal amount, String reference) {
            log.error("Account service DOWN — debit fallback for ref: {}", reference);
            throw new RuntimeException("Account service unavailable. Please try again.");
        }
        @Override
        public void credit(String accountNumber, BigDecimal amount, String reference) {
            log.error("Account service DOWN — credit fallback for ref: {}", reference);
            throw new RuntimeException("Account service unavailable. Please try again.");
        }
        @Override
        public AccountValidationResponse validate(String accountNumber) {
            log.error("Account service DOWN — validate fallback");
            return new AccountValidationResponse(false, false, null, null);
        }
    }
}
