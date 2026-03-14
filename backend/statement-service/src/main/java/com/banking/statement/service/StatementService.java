package com.banking.statement.service;

import com.banking.statement.dto.StatementDtos.*;
import com.banking.statement.entity.Statement;
import com.banking.statement.repository.StatementRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class StatementService {

    private final StatementRepository statementRepository;
    private final StatementPdfService  pdfService;
    private final RestTemplate         restTemplate;

    // ── Request statement generation ────────────────────────────────────────
    @Transactional
    public StatementDto requestStatement(UUID userId, UUID accountId,
                                          String accountNumber, int year, int month) {
        LocalDate statementMonth = LocalDate.of(year, month, 1);

        // Return existing if already generated
        var existing = statementRepository.findByAccountIdAndStatementMonth(accountId, statementMonth);
        if (existing.isPresent() && existing.get().getStatus() == Statement.StatementStatus.COMPLETED) {
            Statement s = existing.get();
            // Refresh pre-signed URL if expired
            if (s.getUrlExpiresAt() != null && s.getUrlExpiresAt().isBefore(LocalDateTime.now())) {
                String freshUrl = pdfService.refreshPresignedUrl(s.getS3Key());
                s.setDownloadUrl(freshUrl);
                s.setUrlExpiresAt(LocalDateTime.now().plusHours(24));
                statementRepository.save(s);
            }
            return toDto(s);
        }

        // Create placeholder record
        Statement stmt = Statement.builder()
                .userId(userId)
                .accountId(accountId)
                .accountNumber(accountNumber)
                .statementMonth(statementMonth)
                .status(Statement.StatementStatus.GENERATING)
                .build();
        stmt = statementRepository.save(stmt);

        // Fetch transactions from transaction-service via internal REST call
        try {
            String url = "http://transaction-service/internal/transactions/"
                    + accountNumber + "?year=" + year + "&month=" + month;

            @SuppressWarnings("unchecked")
            Map<String, Object> txnResponse = restTemplate.getForObject(url, Map.class);

            StatementPdfService.StatementRequest pdfRequest = buildPdfRequest(
                    userId, accountId, accountNumber, statementMonth, txnResponse);

            String downloadUrl = pdfService.generateAndUploadStatement(pdfRequest);

            stmt.setS3Key(extractS3Key(pdfRequest));
            stmt.setDownloadUrl(downloadUrl);
            stmt.setUrlExpiresAt(LocalDateTime.now().plusHours(24));
            stmt.setStatus(Statement.StatementStatus.COMPLETED);

        } catch (Exception e) {
            log.error("Statement generation failed for account {}: {}", accountNumber, e.getMessage());
            stmt.setStatus(Statement.StatementStatus.FAILED);
            stmt.setErrorMessage(e.getMessage());
        }

        return toDto(statementRepository.save(stmt));
    }

    // ── Triggered by Kafka monthly schedule event ────────────────────────────
    @Transactional
    public void processKafkaEvent(StatementGenerationEvent event) {
        try {
            String[] parts = event.getStatementMonth().split("-");
            int year  = Integer.parseInt(parts[0]);
            int month = Integer.parseInt(parts[1]);

            LocalDate statementMonth = LocalDate.of(year, month, 1);
            UUID userId    = UUID.fromString(event.getUserId());
            UUID accountId = UUID.fromString(event.getAccountId());

            // Skip if already generated
            if (statementRepository.findByAccountIdAndStatementMonth(accountId, statementMonth).isPresent()) {
                log.info("Statement already exists for {} {}", event.getAccountNumber(), event.getStatementMonth());
                return;
            }

            requestStatement(userId, accountId, event.getAccountNumber(), year, month);
            log.info("Statement generated via Kafka event for account: {}", event.getAccountNumber());

        } catch (Exception e) {
            log.error("Failed processing statement Kafka event: {}", e.getMessage(), e);
        }
    }

    public List<StatementDto> getStatementsByUser(UUID userId) {
        return statementRepository.findByUserIdOrderByStatementMonthDesc(userId)
                .stream().map(this::toDto).collect(Collectors.toList());
    }

    public List<StatementDto> getStatementsByAccount(UUID accountId) {
        return statementRepository.findByAccountIdOrderByStatementMonthDesc(accountId)
                .stream().map(this::toDto).collect(Collectors.toList());
    }

    // ── Private helpers ──────────────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    private StatementPdfService.StatementRequest buildPdfRequest(
            UUID userId, UUID accountId, String accountNumber,
            LocalDate statementMonth, Map<String, Object> txnResponse) {

        List<Map<String, Object>> rawTxns =
                (List<Map<String, Object>>) txnResponse.getOrDefault("transactions", List.of());

        List<StatementPdfService.StatementRequest.TransactionEntry> entries = rawTxns.stream()
                .map(t -> StatementPdfService.StatementRequest.TransactionEntry.builder()
                        .date(LocalDate.parse(t.get("date").toString()))
                        .description(t.getOrDefault("description", "").toString())
                        .referenceNo(t.getOrDefault("referenceNumber", "").toString())
                        .type(t.getOrDefault("type", "DEBIT").toString())
                        .amount(new BigDecimal(t.getOrDefault("amount", "0").toString()))
                        .build())
                .collect(Collectors.toList());

        return StatementPdfService.StatementRequest.builder()
                .userId(userId)
                .accountId(accountId)
                .accountNumber(accountNumber)
                .accountHolderName(txnResponse.getOrDefault("accountHolderName", "Customer").toString())
                .accountType(txnResponse.getOrDefault("accountType", "SAVINGS").toString())
                .month(statementMonth)
                .openingBalance(new BigDecimal(txnResponse.getOrDefault("openingBalance", "0").toString()))
                .closingBalance(new BigDecimal(txnResponse.getOrDefault("closingBalance", "0").toString()))
                .transactions(entries)
                .build();
    }

    private String extractS3Key(StatementPdfService.StatementRequest req) {
        return String.format("statements/%s/%s/%s-statement.pdf",
                req.getUserId(), req.getAccountId(),
                req.getMonth().toString().substring(0, 7));
    }

    private StatementDto toDto(Statement s) {
        return StatementDto.builder()
                .id(s.getId()).accountId(s.getAccountId())
                .accountNumber(s.getAccountNumber())
                .statementMonth(s.getStatementMonth())
                .status(s.getStatus())
                .downloadUrl(s.getDownloadUrl())
                .urlExpiresAt(s.getUrlExpiresAt())
                .createdAt(s.getCreatedAt())
                .build();
    }
}
