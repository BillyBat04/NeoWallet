package com.neowallet.wallet.dto.response;

import com.neowallet.wallet.entity.enums.UserType;
import com.neowallet.wallet.entity.enums.WalletStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class WalletResponse {

    private String id;
    private String customerId;
    private BigDecimal balance;
    private BigDecimal holdBalance;
    private UserType userType;
    private WalletStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
