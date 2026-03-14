package com.banking.loan.repository;

import com.banking.loan.entity.EmiSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface EmiScheduleRepository extends JpaRepository<EmiSchedule, UUID> {

    List<EmiSchedule> findByLoanId(UUID loanId);

    List<EmiSchedule> findByDueDateAndStatus(LocalDate dueDate, EmiSchedule.EmiStatus status);

    List<EmiSchedule> findByDueDateBeforeAndStatus(LocalDate dueDate, EmiSchedule.EmiStatus status);

    List<EmiSchedule> findByDueDateBetweenAndStatus(LocalDate from, LocalDate to, EmiSchedule.EmiStatus status);
}