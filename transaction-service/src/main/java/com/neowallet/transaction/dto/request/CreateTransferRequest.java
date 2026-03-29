package com.neowallet.transaction.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class CreateTransferRequest {

    @NotBlank
    private String senderWalletId;

    @NotBlank
    private String receiverWalletId;

    @NotNull
    @DecimalMin("1.00")
    private BigDecimal amount;
}
