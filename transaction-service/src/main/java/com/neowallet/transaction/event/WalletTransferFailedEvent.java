package com.neowallet.transaction.event;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class WalletTransferFailedEvent {

    private String transactionId;
    private String senderWalletId;
    private String receiverWalletId;
    private String reason;
    private LocalDateTime processedAt;
}
