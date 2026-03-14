package com.banking.auth.kafka;

import com.banking.auth.entity.User;
import com.fasterxml.jackson.databind.ObjectMapper;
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
public class UserEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public static final String TOPIC_USER_REGISTERED  = "user-registered";
    public static final String TOPIC_USER_UPDATED      = "user-updated";
    public static final String TOPIC_KYC_STATUS        = "kyc-status-update";
    public static final String TOPIC_NOTIFICATIONS     = "notifications";

    public void publishUserRegistered(User user) {
        Map<String, Object> event = new HashMap<>();
        event.put("eventType", "USER_REGISTERED");
        event.put("userId", user.getId().toString());
        event.put("email", user.getEmail());
        event.put("firstName", user.getFirstName());
        event.put("phone", user.getPhone());
        event.put("timestamp", LocalDateTime.now().toString());

        kafkaTemplate.send(TOPIC_USER_REGISTERED, user.getId().toString(), event);

        // Also notify notification-service to send welcome email
        Map<String, Object> notifEvent = new HashMap<>();
        notifEvent.put("eventType", "WELCOME_EMAIL");
        notifEvent.put("userId", user.getId().toString());
        notifEvent.put("email", user.getEmail());
        notifEvent.put("name", user.getFirstName());
        kafkaTemplate.send(TOPIC_NOTIFICATIONS, user.getId().toString(), notifEvent);

        log.info("Published USER_REGISTERED event for userId: {}", user.getId());
    }

    public void publishKycUpdate(User user) {
        Map<String, Object> event = new HashMap<>();
        event.put("eventType", "KYC_STATUS_UPDATED");
        event.put("userId", user.getId().toString());
        event.put("kycStatus", user.getKycStatus().name());
        event.put("timestamp", LocalDateTime.now().toString());

        kafkaTemplate.send(TOPIC_KYC_STATUS, user.getId().toString(), event);
        log.info("Published KYC_STATUS_UPDATED for userId: {}", user.getId());
    }
}
