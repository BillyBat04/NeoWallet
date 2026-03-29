package com.neowallet.wallet.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.neowallet.wallet.event.TransferRequestedEvent;
import com.neowallet.wallet.service.WalletService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TransferRequestedConsumer {

    private final ObjectMapper objectMapper;
    private final WalletService walletService;

    @KafkaListener(topics = "transfer.requested", groupId = "wallet-service")
    public void consume(String payload) throws Exception {
        walletService.processTransferRequested(objectMapper.readValue(payload, TransferRequestedEvent.class));
    }
}
