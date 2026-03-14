package com.banking.account.controller;

import com.banking.account.dto.AccountDtos.*;
import com.banking.account.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    // ── Customer-facing endpoints (via API Gateway, JWT required) ─────────────

    @PostMapping("/api/accounts")
    public ResponseEntity<ApiResponse<AccountDto>> createAccount(
            @RequestHeader("X-User-Id") String userId,
            @Valid @RequestBody CreateAccountRequest request) {
        AccountDto account = accountService.createAccount(UUID.fromString(userId), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Account created successfully", account));
    }

    @GetMapping("/api/accounts")
    public ResponseEntity<ApiResponse<List<AccountDto>>> getMyAccounts(
            @RequestHeader("X-User-Id") String userId) {
        List<AccountDto> accounts = accountService.getAccountsByUserId(UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.success("Accounts fetched", accounts));
    }

    @GetMapping("/api/accounts/{accountId}")
    public ResponseEntity<ApiResponse<AccountDto>> getAccount(
            @PathVariable UUID accountId,
            @RequestHeader("X-User-Id") String userId) {
        AccountDto account = accountService.getAccountById(accountId, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.success("Account fetched", account));
    }

    @GetMapping("/api/accounts/{accountNumber}/balance")
    public ResponseEntity<ApiResponse<BalanceDto>> getBalance(
            @PathVariable String accountNumber,
            @RequestHeader("X-User-Id") String userId) {
        BalanceDto balance = accountService.getBalance(accountNumber, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.success("Balance fetched", balance));
    }

    @PutMapping("/api/accounts/{accountId}/freeze")
    public ResponseEntity<ApiResponse<Void>> freezeAccount(
            @PathVariable UUID accountId) {
        accountService.freezeAccount(accountId);
        return ResponseEntity.ok(ApiResponse.success("Account frozen", null));
    }

    // ── Internal endpoints (called by Transaction Service via Feign) ──────────
    // These bypass the API Gateway and are internal-only

    @PostMapping("/internal/accounts/debit")
    public ResponseEntity<Void> internalDebit(
            @RequestParam String accountNumber,
            @RequestParam BigDecimal amount,
            @RequestParam String reference) {
        accountService.debit(accountNumber, amount, reference);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/internal/accounts/credit")
    public ResponseEntity<Void> internalCredit(
            @RequestParam String accountNumber,
            @RequestParam BigDecimal amount,
            @RequestParam String reference) {
        accountService.credit(accountNumber, amount, reference);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/internal/accounts/validate")
    public ResponseEntity<AccountServiceValidationResponse> internalValidate(
            @RequestParam String accountNumber) {
        // Simplified validation response for Feign clients
        try {
            BalanceDto balance = accountService.getBalance(accountNumber, null);
            return ResponseEntity.ok(new AccountServiceValidationResponse(
                    true, true, balance.getCurrency(), balance.getAvailableBalance()));
        } catch (Exception e) {
            return ResponseEntity.ok(new AccountServiceValidationResponse(
                    false, false, null, null));
        }
    }

    record AccountServiceValidationResponse(
            boolean valid, boolean active,
            String currency, java.math.BigDecimal availableBalance) {}
}
