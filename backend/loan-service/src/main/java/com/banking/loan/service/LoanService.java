package com.banking.loan.service;

import com.banking.loan.dto.LoanDtos.*;
import com.banking.loan.entity.EmiSchedule;
import com.banking.loan.entity.Loan;
import com.banking.loan.kafka.LoanEventProducer;
import com.banking.loan.repository.EmiScheduleRepository;
import com.banking.loan.repository.LoanRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class LoanService {

    private final LoanRepository loanRepository;
    private final EmiScheduleRepository emiScheduleRepository;
    private final LoanEventProducer loanEventProducer;

    // ── Apply for Loan ────────────────────────────────────────────────────────
    @Transactional
    public LoanDto applyForLoan(UUID userId, LoanApplicationRequest request) {
        long activeLoans = loanRepository.countActiveLoans(userId);
        if (activeLoans >= 3) {
            throw new RuntimeException("Maximum active loan limit (3) reached");
        }

        String loanNumber = "LN" + System.currentTimeMillis();
        BigDecimal emi = calculateEmiAmount(
                request.getPrincipalAmount(),
                request.getInterestRate(),
                request.getTenureMonths()
        );

        Loan loan = Loan.builder()
                .loanNumber(loanNumber)
                .userId(userId)
                .accountNumber(request.getAccountNumber())
                .loanType(request.getLoanType())
                .principalAmount(request.getPrincipalAmount())
                .outstandingBalance(request.getPrincipalAmount())
                .interestRate(request.getInterestRate())
                .tenureMonths(request.getTenureMonths())
                .emiAmount(emi)
                .emiDay(request.getEmiDay() != null ? request.getEmiDay() : 1)
                .purpose(request.getPurpose())
                .status(Loan.LoanStatus.PENDING)
                .emisPaid(0)
                .build();

        Loan saved = loanRepository.save(loan);
        log.info("Loan application submitted: {} for user: {}", loanNumber, userId);
        loanEventProducer.publishLoanApplied(saved);
        return toDto(saved);
    }

    // ── Approve ───────────────────────────────────────────────────────────────
    @Transactional
    public LoanDto approveLoan(UUID loanId) {
        Loan loan = getLoanOrThrow(loanId);
        if (loan.getStatus() != Loan.LoanStatus.PENDING &&
                loan.getStatus() != Loan.LoanStatus.UNDER_REVIEW) {
            throw new RuntimeException("Loan is not in approvable state: " + loan.getStatus());
        }
        loan.setStatus(Loan.LoanStatus.APPROVED);
        Loan saved = loanRepository.save(loan);
        loanEventProducer.publishLoanApproved(saved);
        log.info("Loan approved: {}", loanId);
        return toDto(saved);
    }

    // ── Disburse + Generate EMI Schedule (Kafka Event Driven) ─────────────────
    @Transactional
    public LoanDto disburseLoan(UUID loanId) {
        Loan loan = getLoanOrThrow(loanId);
        if (loan.getStatus() != Loan.LoanStatus.APPROVED) {
            throw new RuntimeException("Loan must be approved before disbursement");
        }

        loan.setStatus(Loan.LoanStatus.ACTIVE);
        loan.setDisbursedAt(LocalDateTime.now());
        Loan saved = loanRepository.save(loan);

        // EMI Schedule generate karo aur DB mein save karo
        generateEmiSchedule(saved);

        // Kafka pe publish karo — account credit + notification
        loanEventProducer.publishLoanDisbursed(saved);

        log.info("Loan disbursed: {}", loanId);
        return toDto(saved);
    }

    // ── EMI Schedule Generate karo ────────────────────────────────────────────
    private void generateEmiSchedule(Loan loan) {
        List<EmiSchedule> schedule = new ArrayList<>();
        BigDecimal outstanding = loan.getPrincipalAmount();
        BigDecimal monthlyRate = loan.getInterestRate()
                .divide(BigDecimal.valueOf(1200), 10, RoundingMode.HALF_UP);

        // Emi day se due date calculate karo
        LocalDate disbursedDate = loan.getDisbursedAt().toLocalDate();
        LocalDate dueDate = disbursedDate.plusMonths(1)
                .withDayOfMonth(Math.min(loan.getEmiDay(),
                        disbursedDate.plusMonths(1).lengthOfMonth()));

        for (int i = 1; i <= loan.getTenureMonths(); i++) {
            BigDecimal interest = outstanding.multiply(monthlyRate)
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal principal = loan.getEmiAmount().subtract(interest);
            if (i == loan.getTenureMonths()) {
                // Last EMI mein remaining balance clear karo
                principal = outstanding;
            }
            outstanding = outstanding.subtract(principal).max(BigDecimal.ZERO);

            EmiSchedule emi = EmiSchedule.builder()
                    .loan(loan)
                    .installmentNumber(i)
                    .dueDate(dueDate)
                    .emiAmount(loan.getEmiAmount())
                    .principalComponent(principal)
                    .interestComponent(interest)
                    .outstandingAfter(outstanding)
                    .status(EmiSchedule.EmiStatus.PENDING)
                    .build();

            schedule.add(emi);
            dueDate = dueDate.plusMonths(1);
        }

        emiScheduleRepository.saveAll(schedule);
        log.info("EMI schedule generated: {} installments for loan: {}",
                schedule.size(), loan.getLoanNumber());
    }

    // ── Pay EMI ───────────────────────────────────────────────────────────────
    @Transactional
    public EmiPaymentResult payEmi(UUID loanId, String transactionRef) {
        Loan loan = getLoanOrThrow(loanId);
        if (loan.getStatus() != Loan.LoanStatus.ACTIVE &&
                loan.getStatus() != Loan.LoanStatus.OVERDUE) {
            throw new RuntimeException("Loan is not active for EMI payment");
        }

        // Next pending EMI dhundo
        List<EmiSchedule> pendingEmis = emiScheduleRepository.findByLoanId(loanId)
                .stream()
                .filter(e -> e.getStatus() == EmiSchedule.EmiStatus.PENDING
                        || e.getStatus() == EmiSchedule.EmiStatus.OVERDUE)
                .sorted((a, b) -> a.getInstallmentNumber().compareTo(b.getInstallmentNumber()))
                .collect(Collectors.toList());

        if (pendingEmis.isEmpty()) {
            throw new RuntimeException("No pending EMIs found for loan: " + loanId);
        }

        EmiSchedule currentEmi = pendingEmis.get(0);
        currentEmi.setStatus(EmiSchedule.EmiStatus.PAID);
        currentEmi.setPaidOn(LocalDateTime.now());
        currentEmi.setTransactionReference(transactionRef);
        emiScheduleRepository.save(currentEmi);

        // Loan outstanding update karo
        BigDecimal newOutstanding = loan.getOutstandingBalance()
                .subtract(currentEmi.getPrincipalComponent())
                .max(BigDecimal.ZERO);
        loan.setOutstandingBalance(newOutstanding);
        loan.setEmisPaid(loan.getEmisPaid() + 1);

        // Loan status update karo
        if (newOutstanding.compareTo(BigDecimal.ZERO) == 0) {
            loan.setStatus(Loan.LoanStatus.CLOSED);
            log.info("Loan CLOSED: {}", loan.getLoanNumber());
        } else {
            loan.setStatus(Loan.LoanStatus.ACTIVE);
        }

        Loan saved = loanRepository.save(loan);
        loanEventProducer.publishEmiPaid(saved, currentEmi);

        return EmiPaymentResult.builder()
                .loanNumber(saved.getLoanNumber())
                .installmentNumber(currentEmi.getInstallmentNumber())
                .amountPaid(currentEmi.getEmiAmount())
                .outstandingBalance(saved.getOutstandingBalance())
                .loanClosed(saved.getStatus() == Loan.LoanStatus.CLOSED)
                .build();
    }

    // ── Get User Loans ────────────────────────────────────────────────────────
    public List<LoanDto> getLoansByUser(UUID userId) {
        return loanRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream().map(this::toDto).collect(Collectors.toList());
    }

    // ── EMI Schedule Fetch ────────────────────────────────────────────────────
    public LoanScheduleDto getEmiSchedule(UUID loanId, UUID userId) {
        Loan loan = loanRepository.findByIdAndUserId(loanId, userId)
                .orElseThrow(() -> new RuntimeException("Loan not found"));

        List<EmiScheduleItemDto> items = emiScheduleRepository.findByLoanId(loanId)
                .stream()
                .map(e -> EmiScheduleItemDto.builder()
                        .installmentNumber(e.getInstallmentNumber())
                        .dueDate(e.getDueDate())
                        .emiAmount(e.getEmiAmount())
                        .principalComponent(e.getPrincipalComponent())
                        .interestComponent(e.getInterestComponent())
                        .outstandingAfter(e.getOutstandingAfter())
                        .status(e.getStatus())
                        .paidOn(e.getPaidOn())
                        .build())
                .collect(Collectors.toList());

        return LoanScheduleDto.builder()
                .loanNumber(loan.getLoanNumber())
                .emiAmount(loan.getEmiAmount())
                .tenure(loan.getTenureMonths())
                .emisPaid(loan.getEmisPaid())
                .outstandingBalance(loan.getOutstandingBalance())
                .schedule(items)
                .build();
    }

    // ── EMI Calculator ────────────────────────────────────────────────────────
    public EmiCalculationResult calculateEmiDetails(BigDecimal principal,
                                                    BigDecimal annualRate,
                                                    Integer months) {
        BigDecimal emi = calculateEmiAmount(principal, annualRate, months);
        BigDecimal totalPayable = emi.multiply(BigDecimal.valueOf(months))
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalInterest = totalPayable.subtract(principal)
                .setScale(2, RoundingMode.HALF_UP);

        return EmiCalculationResult.builder()
                .principalAmount(principal)
                .interestRate(annualRate)
                .tenureMonths(months)
                .monthlyEmi(emi)
                .totalPayable(totalPayable)
                .totalInterest(totalInterest)
                .build();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private BigDecimal calculateEmiAmount(BigDecimal principal,
                                          BigDecimal annualRate, Integer months) {
        if (annualRate.compareTo(BigDecimal.ZERO) == 0) {
            return principal.divide(BigDecimal.valueOf(months), 2, RoundingMode.HALF_UP);
        }
        BigDecimal r = annualRate.divide(BigDecimal.valueOf(1200), 10, RoundingMode.HALF_UP);
        BigDecimal onePlusR = BigDecimal.ONE.add(r);
        BigDecimal pow = onePlusR.pow(months);
        return principal.multiply(r).multiply(pow)
                .divide(pow.subtract(BigDecimal.ONE), 2, RoundingMode.HALF_UP);
    }

    private Loan getLoanOrThrow(UUID id) {
        return loanRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Loan not found: " + id));
    }

    private LoanDto toDto(Loan l) {
        return LoanDto.builder()
                .id(l.getId())
                .loanNumber(l.getLoanNumber())
                .userId(l.getUserId())
                .accountNumber(l.getAccountNumber())
                .loanType(l.getLoanType())
                .status(l.getStatus())
                .principalAmount(l.getPrincipalAmount())
                .outstandingBalance(l.getOutstandingBalance())
                .interestRate(l.getInterestRate())
                .tenureMonths(l.getTenureMonths())
                .emiAmount(l.getEmiAmount())
                .emiDay(l.getEmiDay())
                .emisPaid(l.getEmisPaid())
                .purpose(l.getPurpose())
                .disbursedAt(l.getDisbursedAt())
                .createdAt(l.getCreatedAt())
                .build();
    }
}