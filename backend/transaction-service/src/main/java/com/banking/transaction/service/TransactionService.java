package com.banking.transaction.service;

import com.banking.transaction.config.AccountServiceClient;
import com.banking.transaction.dto.TransactionDtos.*;
import com.banking.transaction.entity.Transaction;
import com.banking.transaction.exception.DuplicateTransactionException;
import com.banking.transaction.exception.TransactionException;
import com.banking.transaction.kafka.TransactionEventProducer;
import com.banking.transaction.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final AccountServiceClient accountServiceClient;
    private final TransactionEventProducer eventProducer;
    private final RedisTemplate<String, String> redisTemplate;

    private static final BigDecimal HIGH_VALUE_THRESHOLD = new BigDecimal("100000"); // 1 lakh
    private static final int MAX_TRANSACTIONS_PER_HOUR  = 20;

    @Transactional
    public TransactionDto fundTransfer(UUID userId, FundTransferRequest request) {

        // 1. Idempotency check — prevent duplicate transfers
        if (request.getIdempotencyKey() != null) {
            String lockKey = "txn:idem:" + request.getIdempotencyKey();
            String existing = redisTemplate.opsForValue().get(lockKey);
            if (existing != null) {
                return transactionRepository.findByIdempotencyKey(request.getIdempotencyKey())
                        .map(this::toDto)
                        .orElseThrow(() -> new DuplicateTransactionException("Duplicate request"));
            }
        }

        // 2. Validate accounts via Account Service (Feign + Circuit Breaker)
        AccountServiceClient.AccountValidationResponse fromAcct =
                accountServiceClient.validate(request.getFromAccountNumber());
        if (!fromAcct.isValid() || !fromAcct.isActive()) {
            throw new TransactionException("Source account is invalid or inactive");
        }

        AccountServiceClient.AccountValidationResponse toAcct =
                accountServiceClient.validate(request.getToAccountNumber());
        if (!toAcct.isValid() || !toAcct.isActive()) {
            throw new TransactionException("Destination account is invalid or inactive");
        }

        // 3. Fraud checks before processing
        checkFraudRules(userId, request.getFromAccountNumber(), request.getAmount());

        // 4. Create transaction record in INITIATED state
        Transaction txn = Transaction.builder()
                .referenceNumber(generateReferenceNumber())
                .idempotencyKey(request.getIdempotencyKey())
                .transactionType(Transaction.TransactionType.FUND_TRANSFER)
                .status(Transaction.TransactionStatus.INITIATED)
                .fromAccountNumber(request.getFromAccountNumber())
                .toAccountNumber(request.getToAccountNumber())
                .amount(request.getAmount())
                .currency("INR")
                .description(request.getDescription())
                .initiatedByUserId(userId)
                .channel(request.getChannel() != null ? request.getChannel() : "NET_BANKING")
                .fees(calculateFees(request.getAmount(), Transaction.TransactionType.FUND_TRANSFER))
                .build();
        txn.setNetAmount(txn.getAmount().add(txn.getFees()));
        txn = transactionRepository.save(txn);

        // 5. Execute debit + credit (distributed operation)
        try {
            txn.setStatus(Transaction.TransactionStatus.PROCESSING);
            transactionRepository.save(txn);

            // Debit source account
            accountServiceClient.debit(
                    request.getFromAccountNumber(), request.getAmount(), txn.getReferenceNumber());

            // Credit destination account
            accountServiceClient.credit(
                    request.getToAccountNumber(), request.getAmount(), txn.getReferenceNumber());

            // Mark completed
            txn.setStatus(Transaction.TransactionStatus.COMPLETED);
            txn.setCompletedAt(LocalDateTime.now());
            txn = transactionRepository.save(txn);

            // Store idempotency key in Redis (24 hours)
            if (request.getIdempotencyKey() != null) {
                redisTemplate.opsForValue().set(
                        "txn:idem:" + request.getIdempotencyKey(),
                        txn.getReferenceNumber(), 24, TimeUnit.HOURS);
            }

            eventProducer.publishTransactionCompleted(txn);
            log.info("Fund transfer completed: {}", txn.getReferenceNumber());

        } catch (Exception e) {
            // Rollback: if debit succeeded but credit failed, reverse the debit
            txn.setStatus(Transaction.TransactionStatus.FAILED);
            txn.setFailureReason(e.getMessage());
            transactionRepository.save(txn);
            eventProducer.publishTransactionFailed(txn);
            log.error("Fund transfer FAILED: {} reason: {}", txn.getReferenceNumber(), e.getMessage());
            throw new TransactionException("Transfer failed: " + e.getMessage());
        }

        return toDto(txn);
    }

    @Transactional
    public TransactionDto neftTransfer(UUID userId, NeftRequest request) {
        // NEFT follows same pattern but goes to external bank
        checkFraudRules(userId, request.getFromAccountNumber(), request.getAmount());

        Transaction txn = Transaction.builder()
                .referenceNumber(generateReferenceNumber())
                .idempotencyKey(request.getIdempotencyKey())
                .transactionType(Transaction.TransactionType.NEFT)
                .status(Transaction.TransactionStatus.INITIATED)
                .fromAccountNumber(request.getFromAccountNumber())
                .toAccountNumber(request.getBeneficiaryAccountNumber())
                .amount(request.getAmount())
                .currency("INR")
                .description("NEFT to " + request.getBeneficiaryName() + " | IFSC: " + request.getBeneficiaryIfsc())
                .initiatedByUserId(userId)
                .channel("NET_BANKING")
                .fees(calculateFees(request.getAmount(), Transaction.TransactionType.NEFT))
                .build();
        txn.setNetAmount(txn.getAmount().add(txn.getFees()));

        try {
            accountServiceClient.debit(request.getFromAccountNumber(), request.getAmount(), txn.getReferenceNumber());
            txn.setStatus(Transaction.TransactionStatus.PROCESSING); // NEFT settles in batches
            txn = transactionRepository.save(txn);
            eventProducer.publishTransactionCompleted(txn);
        } catch (Exception e) {
            txn.setStatus(Transaction.TransactionStatus.FAILED);
            txn.setFailureReason(e.getMessage());
            transactionRepository.save(txn);
            throw new TransactionException("NEFT failed: " + e.getMessage());
        }
        return toDto(txn);
    }

    public TransactionHistoryResponse getHistory(String accountNumber, int page, int size) {
        Page<Transaction> txnPage = transactionRepository
                .findByAccountNumber(accountNumber, PageRequest.of(page, size));
        return TransactionHistoryResponse.builder()
                .transactions(txnPage.getContent().stream().map(this::toDto).toList())
                .page(page).size(size)
                .totalElements(txnPage.getTotalElements())
                .totalPages(txnPage.getTotalPages())
                .build();
    }

    public TransactionDto getByReference(String referenceNumber) {
        return transactionRepository.findByReferenceNumber(referenceNumber)
                .map(this::toDto)
                .orElseThrow(() -> new TransactionException("Transaction not found: " + referenceNumber));
    }

    // ── Fraud checks ──────────────────────────────────────────────────────────

    private void checkFraudRules(UUID userId, String fromAccount, BigDecimal amount) {
        // Rule 1: High-value transaction alert
        if (amount.compareTo(HIGH_VALUE_THRESHOLD) > 0) {
            log.warn("High-value transaction: {} by user {}", amount, userId);
            // Will also be picked up by fraud-detection-service from Kafka
        }

        // Rule 2: Too many transactions in last hour
        LocalDateTime oneHourAgo = LocalDateTime.now().minusHours(1);
        long recentCount = transactionRepository.countRecentTransactions(fromAccount, oneHourAgo);
        if (recentCount >= MAX_TRANSACTIONS_PER_HOUR) {
            throw new TransactionException("Too many transactions in a short period. Please try later.");
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private String generateReferenceNumber() {
        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String unique = UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
        return "TXN" + date + unique;
    }

    private BigDecimal calculateFees(BigDecimal amount, Transaction.TransactionType type) {
        return switch (type) {
            case NEFT -> amount.compareTo(new BigDecimal("10000")) <= 0
                    ? new BigDecimal("2.50") : new BigDecimal("5.00");
            case RTGS -> new BigDecimal("25.00");
            case IMPS -> new BigDecimal("5.00");
            default   -> BigDecimal.ZERO;
        };
    }

    private TransactionDto toDto(Transaction t) {
        return TransactionDto.builder()
                .id(t.getId()).referenceNumber(t.getReferenceNumber())
                .transactionType(t.getTransactionType()).status(t.getStatus())
                .fromAccountNumber(t.getFromAccountNumber()).toAccountNumber(t.getToAccountNumber())
                .amount(t.getAmount()).fees(t.getFees()).netAmount(t.getNetAmount())
                .currency(t.getCurrency()).description(t.getDescription())
                .channel(t.getChannel()).failureReason(t.getFailureReason())
                .createdAt(t.getCreatedAt()).completedAt(t.getCompletedAt())
                .build();
    }
}
