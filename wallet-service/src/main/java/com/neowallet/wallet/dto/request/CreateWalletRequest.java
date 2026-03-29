package com.neowallet.wallet.dto.request;

import com.neowallet.wallet.entity.enums.UserType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class CreateWalletRequest {

    @NotBlank
    private String customerId;

    @NotNull
    @DecimalMin("0.00")
    private BigDecimal initialBalance;

    @NotNull
    private UserType userType;
}
