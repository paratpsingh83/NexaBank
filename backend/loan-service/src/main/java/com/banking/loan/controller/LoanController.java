package com.banking.loan.controller;

import com.banking.loan.dto.LoanDtos.*;
import com.banking.loan.service.LoanService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/loans")
@RequiredArgsConstructor
public class LoanController {

    private final LoanService loanService;

    // ── Apply for Loan ────────────────────────────────────────────────────────
    @PostMapping("/apply")
    public ResponseEntity<ApiResponse<LoanDto>> apply(
            @RequestHeader("X-User-Id") String userId,
            @Valid @RequestBody LoanApplicationRequest request) {
        LoanDto loan = loanService.applyForLoan(UUID.fromString(userId), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Loan application submitted", loan));
    }

    // ── Get My Loans ──────────────────────────────────────────────────────────
    @GetMapping
    public ResponseEntity<ApiResponse<List<LoanDto>>> myLoans(
            @RequestHeader("X-User-Id") String userId) {
        List<LoanDto> loans = loanService.getLoansByUser(UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.success("Loans fetched", loans));
    }

    // ── EMI Schedule ──────────────────────────────────────────────────────────
    @GetMapping("/{loanId}/schedule")
    public ResponseEntity<ApiResponse<LoanScheduleDto>> emiSchedule(
            @PathVariable UUID loanId,
            @RequestHeader("X-User-Id") String userId) {
        LoanScheduleDto schedule = loanService.getEmiSchedule(loanId, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.success("EMI schedule fetched", schedule));
    }

    // ── Pay EMI ───────────────────────────────────────────────────────────────
    @PostMapping("/{loanId}/pay-emi")
    public ResponseEntity<ApiResponse<EmiPaymentResult>> payEmi(
            @PathVariable UUID loanId,
            @RequestHeader("X-User-Id") String userId,
            @RequestParam String transactionRef) {
        EmiPaymentResult result = loanService.payEmi(loanId, transactionRef);
        return ResponseEntity.ok(ApiResponse.success("EMI payment recorded", result));
    }

    // ── EMI Calculator ────────────────────────────────────────────────────────
    @GetMapping("/calculate-emi")
    public ResponseEntity<ApiResponse<EmiCalculationResult>> calculateEmi(
            @RequestParam BigDecimal principal,
            @RequestParam BigDecimal interestRate,
            @RequestParam int tenureMonths) {
        EmiCalculationResult result = loanService.calculateEmiDetails(
                principal, interestRate, tenureMonths);
        return ResponseEntity.ok(ApiResponse.success("EMI calculated", result));
    }

    // ── Admin: Approve ────────────────────────────────────────────────────────
    @PutMapping("/{loanId}/approve")
    public ResponseEntity<ApiResponse<LoanDto>> approve(@PathVariable UUID loanId) {
        return ResponseEntity.ok(
                ApiResponse.success("Loan approved", loanService.approveLoan(loanId)));
    }

    // ── Admin: Disburse ───────────────────────────────────────────────────────
    @PutMapping("/{loanId}/disburse")
    public ResponseEntity<ApiResponse<LoanDto>> disburse(@PathVariable UUID loanId) {
        return ResponseEntity.ok(
                ApiResponse.success("Loan disbursed", loanService.disburseLoan(loanId)));
    }
}