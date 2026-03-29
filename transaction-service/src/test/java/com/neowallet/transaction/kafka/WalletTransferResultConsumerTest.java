package com.neowallet.transaction.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.neowallet.transaction.event.WalletTransferFailedEvent;
import com.neowallet.transaction.event.WalletTransferSucceededEvent;
import com.neowallet.transaction.service.TransactionService;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WalletTransferResultConsumerTest {

    @Mock
    ObjectMapper objectMapper;

    @Mock
    TransactionService transactionService;

    @InjectMocks
    WalletTransferResultConsumer consumer;

    @Test
    void consumeSuccess_parsesPayloadAndDelegatesHandleTransferSucceeded() throws Exception {
        String payload = "{\"transactionId\":\"tx-1\"}";
        WalletTransferSucceededEvent event = new WalletTransferSucceededEvent();
        event.setTransactionId("tx-1");
        event.setSenderWalletId("w-sender");
        event.setReceiverWalletId("w-receiver");
        event.setAmount(new BigDecimal("100.00"));
        event.setFee(new BigDecimal("2.00"));
        event.setProcessedAt(LocalDateTime.now());

        when(objectMapper.readValue(payload, WalletTransferSucceededEvent.class)).thenReturn(event);

        consumer.consumeSuccess(payload);

        verify(transactionService).handleTransferSucceeded(event);
    }

    @Test
    void consumeFailed_parsesPayloadAndDelegatesHandleTransferFailed() throws Exception {
        String payload = "{\"transactionId\":\"tx-1\"}";
        WalletTransferFailedEvent event = new WalletTransferFailedEvent();
        event.setTransactionId("tx-1");
        event.setSenderWalletId("w-sender");
        event.setReceiverWalletId("w-receiver");
        event.setReason("INSUFFICIENT_BALANCE");
        event.setProcessedAt(LocalDateTime.now());

        when(objectMapper.readValue(payload, WalletTransferFailedEvent.class)).thenReturn(event);

        consumer.consumeFailed(payload);

        verify(transactionService).handleTransferFailed(event);
    }

    @Test
    void consumeSuccess_malformedJson_propagatesException() throws Exception {
        when(objectMapper.readValue(anyString(), eq(WalletTransferSucceededEvent.class)))
                .thenThrow(new JsonProcessingException("malformed JSON") {});

        assertThatThrownBy(() -> consumer.consumeSuccess("bad-payload"))
                .isInstanceOf(Exception.class);
    }

    @Test
    void consumeFailed_malformedJson_propagatesException() throws Exception {
        when(objectMapper.readValue(anyString(), eq(WalletTransferFailedEvent.class)))
                .thenThrow(new JsonProcessingException("malformed JSON") {});

        assertThatThrownBy(() -> consumer.consumeFailed("bad-payload"))
                .isInstanceOf(Exception.class);
    }
}
