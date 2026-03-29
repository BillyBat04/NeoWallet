package com.neowallet.transaction.event;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class WalletTransferSucceededEvent {

    private String transactionId;
    private String senderWalletId;
    private String receiverWalletId;
    private BigDecimal amount;
    private BigDecimal fee;
    private LocalDateTime processedAt;
}
