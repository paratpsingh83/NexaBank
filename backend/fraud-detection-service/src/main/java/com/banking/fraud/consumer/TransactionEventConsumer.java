package com.banking.fraud.consumer;

import com.banking.fraud.service.FraudDetectionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class TransactionEventConsumer {

    private final FraudDetectionService fraudDetectionService;

    // Listens to every completed transaction in real-time
    @KafkaListener(topics = "transactions", groupId = "fraud-detection-service")
    public void onTransaction(Map<String, Object> event) {
        try {
            String eventType = (String) event.get("eventType");
            if (!"TRANSACTION_COMPLETED".equals(eventType)) return;

            log.info("Fraud check for: {}", event.get("referenceNumber"));
            FraudDetectionService.FraudResult result = fraudDetectionService.analyze(event);

            if (result.decision() == FraudDetectionService.FraudDecision.BLOCK) {
                log.error("FRAUD BLOCKED: {} score={}", result.referenceNumber(), result.riskScore());
            } else if (result.decision() == FraudDetectionService.FraudDecision.REVIEW) {
                log.warn("FRAUD REVIEW: {} score={}", result.referenceNumber(), result.riskScore());
            }
        } catch (Exception e) {
            log.error("Fraud detection error: {}", e.getMessage(), e);
        }
    }
}
