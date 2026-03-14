package com.banking.notification.consumer;

import com.banking.notification.service.EmailService;
import com.banking.notification.service.SmsService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationConsumer {

    private final EmailService emailService;
    private final SmsService smsService;
    private final ObjectMapper objectMapper;

    // Listen to all notification events
    @KafkaListener(topics = "notifications", groupId = "notification-service")
    public void handleNotification(Map<String, Object> event) {
        try {
            String eventType = (String) event.get("eventType");
            log.info("Notification event received: {}", eventType);

            switch (eventType) {
                case "WELCOME_EMAIL"            -> handleWelcomeEmail(event);
                case "TRANSACTION_NOTIFICATION" -> handleTransactionAlert(event);
                case "LOGIN_ALERT"              -> handleLoginAlert(event);
                case "OTP"                      -> handleOtp(event);
                default -> log.warn("Unknown notification eventType: {}", eventType);
            }
        } catch (Exception e) {
            log.error("Failed to process notification event: {}", e.getMessage(), e);
        }
    }

    // Listen to fraud alerts — send urgent notifications
    @KafkaListener(topics = "fraud-alerts", groupId = "notification-service-fraud")
    public void handleFraudAlert(Map<String, Object> event) {
        try {
            log.warn("Fraud alert received: {}", event);
            String userId = (String) event.get("userId");
            String reference = (String) event.get("referenceNumber");
            String reason = (String) event.get("reason");

            emailService.sendFraudAlert(userId, reference, reason);
            smsService.sendFraudAlertSms(userId, reference);
        } catch (Exception e) {
            log.error("Failed to process fraud alert: {}", e.getMessage(), e);
        }
    }

    // Listen to user-registered events
    @KafkaListener(topics = "user-registered", groupId = "notification-service-users")
    public void handleUserRegistered(Map<String, Object> event) {
        try {
            String email = (String) event.get("email");
            String name  = (String) event.get("firstName");
            emailService.sendWelcomeEmail(email, name);
        } catch (Exception e) {
            log.error("Failed to send welcome email: {}", e.getMessage(), e);
        }
    }

    // ── Private handlers ──────────────────────────────────────────────────────

    private void handleWelcomeEmail(Map<String, Object> event) {
        emailService.sendWelcomeEmail(
                (String) event.get("email"),
                (String) event.get("name"));
    }

    private void handleTransactionAlert(Map<String, Object> event) {
        String userId   = (String) event.get("userId");
        String ref      = (String) event.get("referenceNumber");
        String type     = (String) event.get("transactionType");
        Object amtObj   = event.get("amount");
        BigDecimal amount = amtObj instanceof Number
                ? new BigDecimal(amtObj.toString()) : BigDecimal.ZERO;

        emailService.sendTransactionAlert(userId, ref, type, amount);
        smsService.sendTransactionSms(userId, ref, amount);
    }

    private void handleLoginAlert(Map<String, Object> event) {
        emailService.sendLoginAlert(
                (String) event.get("email"),
                (String) event.get("ipAddress"),
                (String) event.get("device"));
    }

    private void handleOtp(Map<String, Object> event) {
        smsService.sendOtp(
                (String) event.get("phone"),
                (String) event.get("otp"));
    }
}
