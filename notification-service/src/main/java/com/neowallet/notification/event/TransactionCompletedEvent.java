package com.neowallet.notification.event;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class TransactionCompletedEvent {

    private String transactionId;
    private String senderWalletId;
    private String receiverWalletId;
    private BigDecimal amount;
    private LocalDateTime completedAt;
}
