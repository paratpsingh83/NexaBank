package com.banking.payment.kafka;

import com.banking.payment.entity.Payment;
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
public class PaymentEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishPaymentSuccess(Payment payment) {
        Map<String, Object> event = buildEvent(payment, "PAYMENT_SUCCESS");
        kafkaTemplate.send("payment-events", payment.getPaymentReference(), event);

        // Trigger notification
        Map<String, Object> notif = new HashMap<>();
        notif.put("eventType", "TRANSACTION_NOTIFICATION");
        notif.put("userId", payment.getUserId().toString());
        notif.put("referenceNumber", payment.getPaymentReference());
        notif.put("amount", payment.getAmount());
        notif.put("transactionType", payment.getPaymentType().name());
        notif.put("fromAccount", payment.getFromAccountNumber());
        notif.put("timestamp", LocalDateTime.now().toString());
        kafkaTemplate.send("notifications", payment.getUserId().toString(), notif);

        log.info("Published PAYMENT_SUCCESS: {}", payment.getPaymentReference());
    }

    public void publishPaymentFailed(Payment payment) {
        Map<String, Object> event = buildEvent(payment, "PAYMENT_FAILED");
        event.put("failureReason", payment.getFailureReason());
        kafkaTemplate.send("payment-events", payment.getPaymentReference(), event);
        log.warn("Published PAYMENT_FAILED: {}", payment.getPaymentReference());
    }

    private Map<String, Object> buildEvent(Payment p, String eventType) {
        Map<String, Object> event = new HashMap<>();
        event.put("eventType", eventType);
        event.put("paymentId", p.getId().toString());
        event.put("paymentReference", p.getPaymentReference());
        event.put("paymentType", p.getPaymentType().name());
        event.put("amount", p.getAmount());
        event.put("userId", p.getUserId().toString());
        event.put("status", p.getStatus().name());
        event.put("timestamp", LocalDateTime.now().toString());
        return event;
    }
}
