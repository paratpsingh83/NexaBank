package com.banking.statement.controller;

import com.banking.statement.dto.StatementDtos.*;
import com.banking.statement.service.StatementService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/statements")
@RequiredArgsConstructor
public class StatementController {

    private final StatementService statementService;

    /**
     * Request generation of a specific month's statement.
     * GET /api/statements/generate?accountId=...&year=2024&month=3
     */
    @GetMapping("/generate")
    public ResponseEntity<ApiResponse<StatementDto>> generateStatement(
            @RequestHeader("X-User-Id")  String userId,
            @RequestParam UUID   accountId,
            @RequestParam String accountNumber,
            @RequestParam int    year,
            @RequestParam int    month) {

        StatementDto dto = statementService.requestStatement(
                UUID.fromString(userId), accountId, accountNumber, year, month);
        return ResponseEntity.ok(ApiResponse.success("Statement ready", dto));
    }

    /** List all statements for the logged-in user */
    @GetMapping
    public ResponseEntity<ApiResponse<List<StatementDto>>> myStatements(
            @RequestHeader("X-User-Id") String userId) {
        List<StatementDto> list = statementService.getStatementsByUser(UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.success("Statements fetched", list));
    }

    /** List all statements for a specific account */
    @GetMapping("/account/{accountId}")
    public ResponseEntity<ApiResponse<List<StatementDto>>> byAccount(
            @RequestHeader("X-User-Id") String userId,
            @PathVariable UUID accountId) {
        List<StatementDto> list = statementService.getStatementsByAccount(accountId);
        return ResponseEntity.ok(ApiResponse.success("Statements fetched", list));
    }
}
