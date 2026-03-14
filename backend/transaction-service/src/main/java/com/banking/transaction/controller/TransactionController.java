package com.banking.transaction.controller;

import com.banking.transaction.dto.TransactionDtos.*;
import com.banking.transaction.service.TransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    // Fund Transfer (within bank)
    @PostMapping("/fund-transfer")
    public ResponseEntity<ApiResponse<TransactionDto>> fundTransfer(
            @RequestHeader("X-User-Id") String userId,
            @Valid @RequestBody FundTransferRequest request) {
        TransactionDto result = transactionService.fundTransfer(UUID.fromString(userId), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Transfer initiated successfully", result));
    }

    // NEFT Transfer (external bank)
    @PostMapping("/neft")
    public ResponseEntity<ApiResponse<TransactionDto>> neftTransfer(
            @RequestHeader("X-User-Id") String userId,
            @Valid @RequestBody NeftRequest request) {
        TransactionDto result = transactionService.neftTransfer(UUID.fromString(userId), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("NEFT transfer initiated", result));
    }

    // Transaction history for an account
    @GetMapping("/history/{accountNumber}")
    public ResponseEntity<ApiResponse<TransactionHistoryResponse>> getHistory(
            @PathVariable String accountNumber,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        TransactionHistoryResponse history = transactionService.getHistory(accountNumber, page, size);
        return ResponseEntity.ok(ApiResponse.success("Transaction history fetched", history));
    }

    // Get single transaction by reference number
    @GetMapping("/{referenceNumber}")
    public ResponseEntity<ApiResponse<TransactionDto>> getByReference(
            @PathVariable String referenceNumber) {
        TransactionDto txn = transactionService.getByReference(referenceNumber);
        return ResponseEntity.ok(ApiResponse.success("Transaction fetched", txn));
    }
}
