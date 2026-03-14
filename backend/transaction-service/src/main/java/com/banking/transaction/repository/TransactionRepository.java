package com.banking.transaction.repository;

import com.banking.transaction.entity.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, UUID> {

    Optional<Transaction> findByReferenceNumber(String referenceNumber);

    Optional<Transaction> findByIdempotencyKey(String idempotencyKey);

    // All transactions for an account (sent or received)
    @Query("""
        SELECT t FROM Transaction t
        WHERE (t.fromAccountNumber = :accountNumber OR t.toAccountNumber = :accountNumber)
        ORDER BY t.createdAt DESC
        """)
    Page<Transaction> findByAccountNumber(String accountNumber, Pageable pageable);

    // All transactions by a user
    Page<Transaction> findByInitiatedByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    // Date range filter
    @Query("""
        SELECT t FROM Transaction t
        WHERE (t.fromAccountNumber = :accountNumber OR t.toAccountNumber = :accountNumber)
        AND t.createdAt BETWEEN :from AND :to
        ORDER BY t.createdAt DESC
        """)
    Page<Transaction> findByAccountNumberAndDateRange(
            String accountNumber, LocalDateTime from, LocalDateTime to, Pageable pageable);

    // For fraud detection - recent transactions count
    @Query("""
        SELECT COUNT(t) FROM Transaction t
        WHERE t.fromAccountNumber = :accountNumber
        AND t.createdAt > :since
        AND t.status = 'COMPLETED'
        """)
    long countRecentTransactions(String accountNumber, LocalDateTime since);
}
