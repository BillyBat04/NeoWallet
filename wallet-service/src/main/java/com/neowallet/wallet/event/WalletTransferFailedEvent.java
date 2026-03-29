package com.neowallet.wallet.event;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class WalletTransferFailedEvent {

    private String transactionId;
    private String senderWalletId;
    private String receiverWalletId;
    private String reason;
    private LocalDateTime processedAt;
}
