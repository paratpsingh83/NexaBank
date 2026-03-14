package com.banking.loan.repository;

import com.banking.loan.entity.Loan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface LoanRepository extends JpaRepository<Loan, UUID> {

    List<Loan> findByUserIdOrderByCreatedAtDesc(UUID userId);

    Optional<Loan> findByIdAndUserId(UUID id, UUID userId);

    Optional<Loan> findByLoanNumber(String loanNumber);

    @Query("SELECT l FROM Loan l WHERE l.status IN ('ACTIVE', 'OVERDUE')")
    List<Loan> findAllActiveLoans();

    @Query("SELECT COUNT(l) FROM Loan l WHERE l.userId = :userId AND l.status IN ('PENDING','UNDER_REVIEW','APPROVED','ACTIVE','OVERDUE')")
    long countActiveLoans(UUID userId);

    List<Loan> findByUserId(UUID userId);
}