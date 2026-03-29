package com.neowallet.transaction.dto.response;

import com.neowallet.transaction.entity.enums.TransactionStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class TransactionResponse {

    private String id;
    private String senderWalletId;
    private String receiverWalletId;
    private BigDecimal amount;
    private String requestedBy;
    private String idempotencyKey;
    private TransactionStatus status;
    private String failureReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
