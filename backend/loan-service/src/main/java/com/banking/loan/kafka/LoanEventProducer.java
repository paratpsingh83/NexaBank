package com.banking.loan.kafka;

import com.banking.loan.entity.EmiSchedule;
import com.banking.loan.entity.Loan;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class LoanEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishLoanApplied(Loan loan) {
        send("loan-events", loan.getUserId().toString(), map(
                "eventType", "LOAN_APPLIED",
                "loanNumber", loan.getLoanNumber(),
                "userId", loan.getUserId().toString(),
                "loanType", loan.getLoanType().name(),
                "amount", loan.getPrincipalAmount()
        ));
        log.info("Published LOAN_APPLIED: {}", loan.getLoanNumber());
    }

    public void publishLoanApproved(Loan loan) {
        send("loan-events", loan.getUserId().toString(), map(
                "eventType", "LOAN_APPROVED",
                "loanNumber", loan.getLoanNumber(),
                "userId", loan.getUserId().toString()
        ));
        send("notifications", loan.getUserId().toString(), map(
                "eventType", "LOAN_APPROVED_NOTIFICATION",
                "userId", loan.getUserId().toString(),
                "loanNumber", loan.getLoanNumber()
        ));
        log.info("Published LOAN_APPROVED: {}", loan.getLoanNumber());
    }

    public void publishLoanDisbursed(Loan loan) {
        // Account service ko credit karne ke liye
        send("loan-events", loan.getUserId().toString(), map(
                "eventType", "LOAN_DISBURSED",
                "loanNumber", loan.getLoanNumber(),
                "userId", loan.getUserId().toString(),
                "accountNumber", loan.getAccountNumber(),
                "amount", loan.getPrincipalAmount()
        ));
        // User notification
        send("notifications", loan.getUserId().toString(), map(
                "eventType", "LOAN_DISBURSED_NOTIFICATION",
                "userId", loan.getUserId().toString(),
                "loanNumber", loan.getLoanNumber(),
                "amount", loan.getPrincipalAmount()
        ));
        log.info("Published LOAN_DISBURSED: {}", loan.getLoanNumber());
    }

    public void publishEmiPaid(Loan loan, EmiSchedule emi) {
        send("loan-events", loan.getUserId().toString(), map(
                "eventType", "EMI_PAID",
                "loanNumber", loan.getLoanNumber(),
                "userId", loan.getUserId().toString(),
                "installmentNumber", emi.getInstallmentNumber(),
                "amountPaid", emi.getEmiAmount(),
                "outstandingBalance", loan.getOutstandingBalance()
        ));
        send("notifications", loan.getUserId().toString(), map(
                "eventType", "EMI_PAID_NOTIFICATION",
                "userId", loan.getUserId().toString(),
                "loanNumber", loan.getLoanNumber(),
                "amountPaid", emi.getEmiAmount(),
                "outstandingBalance", loan.getOutstandingBalance()
        ));
        log.info("Published EMI_PAID: loan={}, installment={}",
                loan.getLoanNumber(), emi.getInstallmentNumber());
    }

    public void publishEmiDueReminder(EmiSchedule emi) {
        send("notifications", emi.getLoan().getUserId().toString(), map(
                "eventType", "EMI_DUE_TODAY",
                "userId", emi.getLoan().getUserId().toString(),
                "loanNumber", emi.getLoan().getLoanNumber(),
                "installmentNumber", emi.getInstallmentNumber(),
                "dueDate", emi.getDueDate().toString(),
                "emiAmount", emi.getEmiAmount()
        ));
        log.info("Published EMI_DUE_TODAY: loan={}", emi.getLoan().getLoanNumber());
    }

    public void publishEmiUpcomingReminder(EmiSchedule emi) {
        send("notifications", emi.getLoan().getUserId().toString(), map(
                "eventType", "EMI_UPCOMING_REMINDER",
                "userId", emi.getLoan().getUserId().toString(),
                "loanNumber", emi.getLoan().getLoanNumber(),
                "dueDate", emi.getDueDate().toString(),
                "emiAmount", emi.getEmiAmount()
        ));
        log.info("Published EMI_UPCOMING_REMINDER: loan={}", emi.getLoan().getLoanNumber());
    }

    public void publishLoanOverdue(Loan loan, EmiSchedule emi) {
        send("notifications", loan.getUserId().toString(), map(
                "eventType", "LOAN_OVERDUE",
                "userId", loan.getUserId().toString(),
                "loanNumber", loan.getLoanNumber(),
                "overdueInstallment", emi.getInstallmentNumber(),
                "outstandingBalance", loan.getOutstandingBalance()
        ));
        send("fraud-alerts", loan.getUserId().toString(), map(
                "eventType", "LOAN_OVERDUE_ALERT",
                "loanNumber", loan.getLoanNumber(),
                "userId", loan.getUserId().toString()
        ));
        log.warn("Published LOAN_OVERDUE: loan={}", loan.getLoanNumber());
    }

    public void publishLoanStatusChanged(Loan loan) {
        send("loan-events", loan.getUserId().toString(), map(
                "eventType", "LOAN_STATUS_CHANGED",
                "loanNumber", loan.getLoanNumber(),
                "status", loan.getStatus().name()
        ));
    }

    // Helper
    private void send(String topic, String key, Map<String, Object> payload) {
        payload.put("timestamp", LocalDateTime.now().toString());
        kafkaTemplate.send(topic, key, payload);
    }

    private Map<String, Object> map(Object... kv) {
        Map<String, Object> m = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put(kv[i].toString(), kv[i + 1]);
        }
        return m;
    }
}