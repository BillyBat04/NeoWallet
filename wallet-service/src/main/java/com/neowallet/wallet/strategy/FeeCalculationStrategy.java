package com.neowallet.wallet.strategy;

import com.neowallet.wallet.entity.enums.UserType;

import java.math.BigDecimal;

public interface FeeCalculationStrategy {

    BigDecimal calculateFee(BigDecimal amount);

    UserType getSupportedUserType();
}
