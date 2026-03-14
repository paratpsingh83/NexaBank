package com.banking.statement.consumer;

import com.banking.statement.dto.StatementDtos.StatementGenerationEvent;
import com.banking.statement.service.StatementService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class StatementEventConsumer {

    private final StatementService statementService;

    @KafkaListener(
        topics = "statement-requests",
        groupId = "statement-service-group",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void onStatementRequest(
            @Payload StatementGenerationEvent event,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
            @Header(KafkaHeaders.OFFSET) long offset) {

        log.info("Received statement request: account={} month={} [topic={}, partition={}, offset={}]",
                event.getAccountNumber(), event.getStatementMonth(), topic, partition, offset);

        if ("MONTHLY_STATEMENT_REQUEST".equals(event.getEventType())) {
            statementService.processKafkaEvent(event);
        } else {
            log.warn("Unknown event type: {}", event.getEventType());
        }
    }
}
