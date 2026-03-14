package com.banking.loan.scheduler;

import com.banking.loan.entity.EmiSchedule;
import com.banking.loan.entity.Loan;
import com.banking.loan.kafka.LoanEventProducer;
import com.banking.loan.repository.EmiScheduleRepository;
import com.banking.loan.repository.LoanRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class EmiScheduler {

    private final LoanRepository loanRepository;
    private final EmiScheduleRepository emiScheduleRepository;
    private final LoanEventProducer loanEventProducer;

    // ── 1. Aaj due EMIs ka reminder — subah 9 baje ───────────────────────────
    // Kafka pe publish karta hai → Notification service consume karta hai
    @Scheduled(cron = "0 0 9 * * *")
    @Transactional
    public void sendTodayEmiReminders() {
        LocalDate today = LocalDate.now();
        log.info("EMI Scheduler: Sending due reminders for {}", today);

        List<EmiSchedule> dueEmis = emiScheduleRepository
                .findByDueDateAndStatus(today, EmiSchedule.EmiStatus.PENDING);

        for (EmiSchedule emi : dueEmis) {
            try {
                loanEventProducer.publishEmiDueReminder(emi);
            } catch (Exception e) {
                log.error("Error sending EMI reminder: loanId={}, installment={}",
                        emi.getLoan().getId(), emi.getInstallmentNumber(), e);
            }
        }
        log.info("EMI due reminders sent: {}", dueEmis.size());
    }

    // ── 2. 3 din pehle advance reminder — subah 10 baje ──────────────────────
    @Scheduled(cron = "0 0 10 * * *")
    @Transactional
    public void sendUpcomingEmiReminders() {
        LocalDate threeDaysLater = LocalDate.now().plusDays(3);
        log.info("EMI Scheduler: Sending upcoming reminders for {}", threeDaysLater);

        List<EmiSchedule> upcomingEmis = emiScheduleRepository
                .findByDueDateAndStatus(threeDaysLater, EmiSchedule.EmiStatus.PENDING);

        for (EmiSchedule emi : upcomingEmis) {
            loanEventProducer.publishEmiUpcomingReminder(emi);
        }
        log.info("Upcoming EMI reminders sent: {}", upcomingEmis.size());
    }

    // ── 3. Overdue EMIs mark karo — raat 11:59 baje ──────────────────────────
    @Scheduled(cron = "0 59 23 * * *")
    @Transactional
    public void markOverdueEmis() {
        LocalDate yesterday = LocalDate.now().minusDays(1);
        log.info("EMI Scheduler: Marking overdue EMIs before {}", yesterday);

        List<EmiSchedule> overdueEmis = emiScheduleRepository
                .findByDueDateBeforeAndStatus(yesterday, EmiSchedule.EmiStatus.PENDING);

        for (EmiSchedule emi : overdueEmis) {
            try {
                // EMI overdue mark karo
                emi.setStatus(EmiSchedule.EmiStatus.OVERDUE);
                emiScheduleRepository.save(emi);

                // Loan bhi overdue mark karo
                Loan loan = emi.getLoan();
                if (loan.getStatus() == Loan.LoanStatus.ACTIVE) {
                    loan.setStatus(Loan.LoanStatus.OVERDUE);
                    loanRepository.save(loan);

                    // Kafka pe publish karo
                    loanEventProducer.publishLoanOverdue(loan, emi);
                }
            } catch (Exception e) {
                log.error("Error marking overdue EMI: {}", emi.getId(), e);
            }
        }
        log.info("Overdue EMIs marked: {}", overdueEmis.size());
    }
}