package com.banking.account.service;

import com.banking.account.config.AccountNumberGenerator;
import com.banking.account.dto.AccountDtos.*;
import com.banking.account.entity.Account;
import com.banking.account.exception.AccountException;
import com.banking.account.exception.InsufficientFundsException;
import com.banking.account.kafka.AccountEventProducer;
import com.banking.account.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccountService {

    private final AccountRepository accountRepository;
    private final AccountNumberGenerator accountNumberGenerator;
    private final AccountEventProducer eventProducer;

    @Transactional
    public AccountDto createAccount(UUID userId, CreateAccountRequest request) {
        // One primary account per type per user
        if (request.isPrimary()) {
            accountRepository.findByUserIdAndAccountTypeAndIsPrimaryTrue(userId, request.getAccountType())
                    .ifPresent(a -> { throw new AccountException("Primary " + request.getAccountType() + " account already exists"); });
        }

        Account account = Account.builder()
                .accountNumber(accountNumberGenerator.generate())
                .userId(userId)
                .accountType(request.getAccountType())
                .status(Account.AccountStatus.ACTIVE)
                .balance(request.getInitialDeposit() != null ? request.getInitialDeposit() : BigDecimal.ZERO)
                .availableBalance(request.getInitialDeposit() != null ? request.getInitialDeposit() : BigDecimal.ZERO)
                .minimumBalance(getMinimumBalance(request.getAccountType()))
                .currency("INR")
                .ifscCode("BANK0001234")
                .branchName(request.getBranchName())
                .nomineeName(request.getNomineeName())
                .isPrimary(request.isPrimary())
                .interestRate(getInterestRate(request.getAccountType()))
                .build();

        Account saved = accountRepository.save(account);
        eventProducer.publishAccountCreated(saved);
        log.info("Account created: {} for userId: {}", saved.getAccountNumber(), userId);
        return toDto(saved);
    }

    public List<AccountDto> getAccountsByUserId(UUID userId) {
        return accountRepository.findByUserId(userId).stream()
                .map(this::toDto).collect(Collectors.toList());
    }

    public AccountDto getAccountById(UUID accountId, UUID userId) {
        Account account = accountRepository.findByIdAndUserId(accountId, userId)
                .orElseThrow(() -> new AccountException("Account not found"));
        return toDto(account);
    }

    public BalanceDto getBalance(String accountNumber, UUID userId) {
        Account account = accountRepository.findByAccountNumberAndUserId(accountNumber, userId)
                .orElseThrow(() -> new AccountException("Account not found"));
        return BalanceDto.builder()
                .accountNumber(account.getAccountNumber())
                .balance(account.getBalance())
                .availableBalance(account.getAvailableBalance())
                .currency(account.getCurrency())
                .asOf(LocalDateTime.now())
                .build();
    }

    // Called internally by Transaction Service via Feign
    @Transactional
    public void debit(String accountNumber, BigDecimal amount, String reference) {
        Account account = accountRepository.findByAccountNumberWithLock(accountNumber)
                .orElseThrow(() -> new AccountException("Account not found: " + accountNumber));

        if (account.getStatus() != Account.AccountStatus.ACTIVE) {
            throw new AccountException("Account is not active: " + accountNumber);
        }
        if (account.getAvailableBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException("Insufficient funds. Available: " + account.getAvailableBalance());
        }

        account.setBalance(account.getBalance().subtract(amount));
        account.setAvailableBalance(account.getAvailableBalance().subtract(amount));
        accountRepository.save(account);

        eventProducer.publishBalanceUpdated(account, "DEBIT", amount, reference);
        log.info("Debited {} from account {} ref: {}", amount, accountNumber, reference);
    }

    @Transactional
    public void credit(String accountNumber, BigDecimal amount, String reference) {
        Account account = accountRepository.findByAccountNumberWithLock(accountNumber)
                .orElseThrow(() -> new AccountException("Account not found: " + accountNumber));

        account.setBalance(account.getBalance().add(amount));
        account.setAvailableBalance(account.getAvailableBalance().add(amount));
        accountRepository.save(account);

        eventProducer.publishBalanceUpdated(account, "CREDIT", amount, reference);
        log.info("Credited {} to account {} ref: {}", amount, accountNumber, reference);
    }

    @Transactional
    public void freezeAccount(UUID accountId) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new AccountException("Account not found"));
        account.setStatus(Account.AccountStatus.FROZEN);
        accountRepository.save(account);
        eventProducer.publishAccountStatusChanged(account);
    }

    private BigDecimal getMinimumBalance(Account.AccountType type) {
        return switch (type) {
            case SAVINGS  -> new BigDecimal("1000");
            case CURRENT  -> new BigDecimal("10000");
            default       -> BigDecimal.ZERO;
        };
    }

    private BigDecimal getInterestRate(Account.AccountType type) {
        return switch (type) {
            case SAVINGS         -> new BigDecimal("3.5");
            case FIXED_DEPOSIT   -> new BigDecimal("6.5");
            case RECURRING_DEPOSIT -> new BigDecimal("5.5");
            default              -> BigDecimal.ZERO;
        };
    }

    private AccountDto toDto(Account a) {
        return AccountDto.builder()
                .id(a.getId()).accountNumber(a.getAccountNumber())
                .userId(a.getUserId()).accountType(a.getAccountType())
                .status(a.getStatus()).balance(a.getBalance())
                .availableBalance(a.getAvailableBalance())
                .currency(a.getCurrency()).ifscCode(a.getIfscCode())
                .branchName(a.getBranchName()).isPrimary(a.isPrimary())
                .createdAt(a.getCreatedAt()).build();
    }
}
