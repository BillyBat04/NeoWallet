package com.neowallet.notification.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.neowallet.notification.event.TransactionCompletedEvent;
import com.neowallet.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TransactionCompletedConsumer {

    private final ObjectMapper objectMapper;
    private final NotificationService notificationService;

    @KafkaListener(topics = "transaction.completed", groupId = "notification-service")
    public void consume(String payload) throws Exception {
        notificationService.handleTransactionCompleted(objectMapper.readValue(payload, TransactionCompletedEvent.class));
    }
}
