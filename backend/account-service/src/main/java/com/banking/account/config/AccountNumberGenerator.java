package com.banking.account.config;

import com.banking.account.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicLong;

@Component
@RequiredArgsConstructor
public class AccountNumberGenerator {

    private final AccountRepository accountRepository;
    // Branch code + date + sequence — 16 digits
    private static final String BRANCH_CODE = "0001";
    private final AtomicLong sequence = new AtomicLong(System.currentTimeMillis() % 100000);

    public String generate() {
        String date  = LocalDate.now().format(DateTimeFormatter.ofPattern("yyMMdd"));
        String seq   = String.format("%06d", sequence.incrementAndGet() % 1000000);
        String candidate = BRANCH_CODE + date + seq;
        // Ensure uniqueness (extremely rare collision)
        while (accountRepository.existsByAccountNumber(candidate)) {
            seq       = String.format("%06d", sequence.incrementAndGet() % 1000000);
            candidate = BRANCH_CODE + date + seq;
        }
        return candidate;
    }
}
