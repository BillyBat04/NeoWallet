package com.neowallet.notification.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.neowallet.notification.event.TransactionCompletedEvent;
import com.neowallet.notification.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fasterxml.jackson.core.JsonProcessingException;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionCompletedConsumerTest {

    @Mock
    ObjectMapper objectMapper;

    @Mock
    NotificationService notificationService;

    @InjectMocks
    TransactionCompletedConsumer consumer;

    @Test
    void consume_parsesPayloadAndDelegatesHandleTransactionCompleted() throws Exception {
        String payload = "{\"transactionId\":\"tx-1\"}";
        TransactionCompletedEvent event = new TransactionCompletedEvent();
        event.setTransactionId("tx-1");
        event.setSenderWalletId("w-sender");
        event.setReceiverWalletId("w-receiver");
        event.setAmount(new BigDecimal("100.00"));
        event.setCompletedAt(LocalDateTime.now());

        when(objectMapper.readValue(payload, TransactionCompletedEvent.class)).thenReturn(event);

        consumer.consume(payload);

        verify(notificationService).handleTransactionCompleted(event);
    }

    @Test
    void consume_malformedJson_propagatesException() throws Exception {
        when(objectMapper.readValue(anyString(), eq(TransactionCompletedEvent.class)))
                .thenThrow(new JsonProcessingException("malformed JSON") {});

        assertThatThrownBy(() -> consumer.consume("bad-payload"))
                .isInstanceOf(Exception.class);
    }

    @Test
    void consume_serviceThrowsException_propagatesException() throws Exception {
        String payload = "{\"transactionId\":\"tx-99\"}";
        TransactionCompletedEvent event = new TransactionCompletedEvent();
        event.setTransactionId("tx-99");

        when(objectMapper.readValue(payload, TransactionCompletedEvent.class)).thenReturn(event);
        doThrow(new RuntimeException("notification failed")).when(notificationService).handleTransactionCompleted(event);

        assertThatThrownBy(() -> consumer.consume(payload))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("notification failed");
    }
}
