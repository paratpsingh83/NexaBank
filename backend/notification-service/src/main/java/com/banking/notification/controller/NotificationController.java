package com.banking.notification.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    /**
     * Health check / status endpoint.
     * Primary notification delivery is event-driven via Kafka consumers.
     * This endpoint allows the API Gateway to verify the service is alive
     * and can be used for admin-triggered test notifications.
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> status() {
        return ResponseEntity.ok(Map.of(
                "service",   "notification-service",
                "status",    "UP",
                "transport", "Kafka consumer active",
                "channels",  new String[]{"EMAIL (AWS SES)", "SMS (AWS SNS)"},
                "timestamp", LocalDateTime.now().toString()
        ));
    }
}
