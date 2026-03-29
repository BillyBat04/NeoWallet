package com.neowallet.transaction.event;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class TransferRequestedEvent {

    private String transactionId;
    private String senderWalletId;
    private String receiverWalletId;
    private BigDecimal amount;
    private String idempotencyKey;
    private LocalDateTime requestedAt;
}
