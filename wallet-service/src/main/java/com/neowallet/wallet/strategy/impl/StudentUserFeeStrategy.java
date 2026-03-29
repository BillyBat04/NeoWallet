package com.neowallet.wallet.strategy.impl;

import com.neowallet.wallet.entity.enums.UserType;
import com.neowallet.wallet.strategy.FeeCalculationStrategy;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class StudentUserFeeStrategy implements FeeCalculationStrategy {

    private static final BigDecimal RATE = new BigDecimal("0.01");

    @Override
    public BigDecimal calculateFee(BigDecimal amount) {
        return amount.multiply(RATE);
    }

    @Override
    public UserType getSupportedUserType() {
        return UserType.STUDENT;
    }
}
