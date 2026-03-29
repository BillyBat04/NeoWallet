package com.neowallet.wallet.strategy.impl;

import com.neowallet.wallet.entity.enums.UserType;
import com.neowallet.wallet.strategy.FeeCalculationStrategy;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class VipUserFeeStrategy implements FeeCalculationStrategy {

    @Override
    public BigDecimal calculateFee(BigDecimal amount) {
        return BigDecimal.ZERO;
    }

    @Override
    public UserType getSupportedUserType() {
        return UserType.VIP;
    }
}
