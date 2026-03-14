package com.banking.account.kafka;

import com.banking.account.entity.Account;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class AccountEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishAccountCreated(Account account) {
        Map<String, Object> event = new HashMap<>();
        event.put("eventType", "ACCOUNT_CREATED");
        event.put("accountId", account.getId().toString());
        event.put("accountNumber", account.getAccountNumber());
        event.put("userId", account.getUserId().toString());
        event.put("accountType", account.getAccountType().name());
        event.put("timestamp", LocalDateTime.now().toString());
        kafkaTemplate.send("account-updates", account.getUserId().toString(), event);
        log.info("Published ACCOUNT_CREATED for account: {}", account.getAccountNumber());
    }

    public void publishBalanceUpdated(Account account, String operation,
                                       BigDecimal amount, String reference) {
        Map<String, Object> event = new HashMap<>();
        event.put("eventType", "BALANCE_UPDATED");
        event.put("accountNumber", account.getAccountNumber());
        event.put("userId", account.getUserId().toString());
        event.put("operation", operation);
        event.put("amount", amount);
        event.put("newBalance", account.getBalance());
        event.put("reference", reference);
        event.put("timestamp", LocalDateTime.now().toString());
        kafkaTemplate.send("account-updates", account.getAccountNumber(), event);
    }

    public void publishAccountStatusChanged(Account account) {
        Map<String, Object> event = new HashMap<>();
        event.put("eventType", "ACCOUNT_STATUS_CHANGED");
        event.put("accountNumber", account.getAccountNumber());
        event.put("userId", account.getUserId().toString());
        event.put("status", account.getStatus().name());
        event.put("timestamp", LocalDateTime.now().toString());
        kafkaTemplate.send("account-updates", account.getAccountNumber(), event);
    }
}
