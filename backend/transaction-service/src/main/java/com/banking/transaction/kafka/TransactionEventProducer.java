package com.banking.transaction.kafka;

import com.banking.transaction.entity.Transaction;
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
public class TransactionEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public static final String TOPIC_TRANSACTIONS    = "transactions";
    public static final String TOPIC_FRAUD_ALERTS    = "fraud-alerts";
    public static final String TOPIC_NOTIFICATIONS   = "notifications";
    public static final String TOPIC_AUDIT_LOGS      = "audit-logs";

    public void publishTransactionCompleted(Transaction txn) {
        Map<String, Object> event = buildBaseEvent(txn, "TRANSACTION_COMPLETED");
        kafkaTemplate.send(TOPIC_TRANSACTIONS, txn.getReferenceNumber(), event);

        // Trigger notification
        Map<String, Object> notif = new HashMap<>();
        notif.put("eventType", "TRANSACTION_NOTIFICATION");
        notif.put("userId", txn.getInitiatedByUserId().toString());
        notif.put("referenceNumber", txn.getReferenceNumber());
        notif.put("amount", txn.getAmount());
        notif.put("transactionType", txn.getTransactionType().name());
        notif.put("fromAccount", txn.getFromAccountNumber());
        notif.put("toAccount", txn.getToAccountNumber());
        notif.put("timestamp", LocalDateTime.now().toString());
        kafkaTemplate.send(TOPIC_NOTIFICATIONS, txn.getInitiatedByUserId().toString(), notif);

        // Audit log
        publishAuditLog(txn, "TRANSACTION_COMPLETED");

        log.info("Published TRANSACTION_COMPLETED: {}", txn.getReferenceNumber());
    }

    public void publishTransactionFailed(Transaction txn) {
        Map<String, Object> event = buildBaseEvent(txn, "TRANSACTION_FAILED");
        event.put("failureReason", txn.getFailureReason());
        kafkaTemplate.send(TOPIC_TRANSACTIONS, txn.getReferenceNumber(), event);
        publishAuditLog(txn, "TRANSACTION_FAILED");
        log.warn("Published TRANSACTION_FAILED: {}", txn.getReferenceNumber());
    }

    public void publishFraudSuspected(Transaction txn, String reason) {
        Map<String, Object> alert = new HashMap<>();
        alert.put("eventType", "FRAUD_SUSPECTED");
        alert.put("transactionId", txn.getId().toString());
        alert.put("referenceNumber", txn.getReferenceNumber());
        alert.put("userId", txn.getInitiatedByUserId().toString());
        alert.put("fromAccount", txn.getFromAccountNumber());
        alert.put("amount", txn.getAmount());
        alert.put("reason", reason);
        alert.put("timestamp", LocalDateTime.now().toString());
        kafkaTemplate.send(TOPIC_FRAUD_ALERTS, txn.getFromAccountNumber(), alert);
        log.warn("Published FRAUD_SUSPECTED: {} reason: {}", txn.getReferenceNumber(), reason);
    }

    private void publishAuditLog(Transaction txn, String action) {
        Map<String, Object> audit = new HashMap<>();
        audit.put("eventType", "AUDIT");
        audit.put("action", action);
        audit.put("entityType", "TRANSACTION");
        audit.put("entityId", txn.getId().toString());
        audit.put("userId", txn.getInitiatedByUserId().toString());
        audit.put("details", Map.of(
                "referenceNumber", txn.getReferenceNumber(),
                "amount", txn.getAmount(),
                "type", txn.getTransactionType().name()
        ));
        audit.put("timestamp", LocalDateTime.now().toString());
        kafkaTemplate.send(TOPIC_AUDIT_LOGS, txn.getId().toString(), audit);
    }

    private Map<String, Object> buildBaseEvent(Transaction txn, String eventType) {
        Map<String, Object> event = new HashMap<>();
        event.put("eventType", eventType);
        event.put("transactionId", txn.getId().toString());
        event.put("referenceNumber", txn.getReferenceNumber());
        event.put("transactionType", txn.getTransactionType().name());
        event.put("fromAccount", txn.getFromAccountNumber());
        event.put("toAccount", txn.getToAccountNumber());
        event.put("amount", txn.getAmount());
        event.put("currency", txn.getCurrency());
        event.put("status", txn.getStatus().name());
        event.put("userId", txn.getInitiatedByUserId().toString());
        event.put("timestamp", LocalDateTime.now().toString());
        return event;
    }
}
