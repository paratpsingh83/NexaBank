package com.banking.statement.repository;

import com.banking.statement.entity.Statement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface StatementRepository extends JpaRepository<Statement, UUID> {

    List<Statement> findByUserIdOrderByStatementMonthDesc(UUID userId);

    List<Statement> findByAccountIdOrderByStatementMonthDesc(UUID accountId);

    Optional<Statement> findByAccountIdAndStatementMonth(UUID accountId, LocalDate month);
}
