package com.neowallet.transaction.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.neowallet.transaction.event.WalletTransferFailedEvent;
import com.neowallet.transaction.event.WalletTransferSucceededEvent;
import com.neowallet.transaction.service.TransactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WalletTransferResultConsumer {

    private final ObjectMapper objectMapper;
    private final TransactionService transactionService;

    @KafkaListener(topics = "wallet.transfer.succeeded", groupId = "transaction-service")
    public void consumeSuccess(String payload) throws Exception {
        transactionService.handleTransferSucceeded(objectMapper.readValue(payload, WalletTransferSucceededEvent.class));
    }

    @KafkaListener(topics = "wallet.transfer.failed", groupId = "transaction-service")
    public void consumeFailed(String payload) throws Exception {
        transactionService.handleTransferFailed(objectMapper.readValue(payload, WalletTransferFailedEvent.class));
    }
}
