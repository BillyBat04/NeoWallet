package com.neowallet.wallet.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.neowallet.wallet.event.TransferRequestedEvent;
import com.neowallet.wallet.service.WalletService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fasterxml.jackson.core.JsonProcessingException;
import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransferRequestedConsumerTest {

    @Mock
    ObjectMapper objectMapper;

    @Mock
    WalletService walletService;

    @InjectMocks
    TransferRequestedConsumer consumer;

    @Test
    void consume_parsesPayloadAndDelegatesToWalletService() throws Exception {
        String payload = "{\"transactionId\":\"tx-1\"}";
        TransferRequestedEvent event = TransferRequestedEvent.builder()
                .transactionId("tx-1")
                .senderWalletId("w-sender")
                .receiverWalletId("w-receiver")
                .amount(new BigDecimal("200.00"))
                .idempotencyKey("ik-abc")
                .build();

        when(objectMapper.readValue(payload, TransferRequestedEvent.class)).thenReturn(event);

        consumer.consume(payload);

        verify(walletService).processTransferRequested(event);
    }

    @Test
    void consume_malformedJson_propagatesException() throws Exception {
        String badPayload = "not-valid-json";

        when(objectMapper.readValue(anyString(), eq(TransferRequestedEvent.class)))
                .thenThrow(new JsonProcessingException("malformed JSON") {});

        assertThatThrownBy(() -> consumer.consume(badPayload))
                .isInstanceOf(Exception.class);
    }

    @Test
    void consume_serviceThrowsException_propagatesException() throws Exception {
        String payload = "{\"transactionId\":\"tx-2\"}";
        TransferRequestedEvent event = TransferRequestedEvent.builder()
                .transactionId("tx-2")
                .build();

        when(objectMapper.readValue(payload, TransferRequestedEvent.class)).thenReturn(event);
        doThrow(new RuntimeException("insufficient balance")).when(walletService).processTransferRequested(event);

        assertThatThrownBy(() -> consumer.consume(payload))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("insufficient balance");
    }
}
