package com.neowallet.wallet.strategy;

import com.neowallet.wallet.entity.enums.UserType;
import com.neowallet.wallet.strategy.impl.NormalUserFeeStrategy;
import com.neowallet.wallet.strategy.impl.StudentUserFeeStrategy;
import com.neowallet.wallet.strategy.impl.VipUserFeeStrategy;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class FeeStrategyTest {

    @Test
    void normalUser_fee_is2Percent() {
        NormalUserFeeStrategy strategy = new NormalUserFeeStrategy();
        BigDecimal fee = strategy.calculateFee(new BigDecimal("100000.00"));
        assertThat(fee).isEqualByComparingTo(new BigDecimal("2000.0000"));
    }

    @Test
    void studentUser_fee_is1Percent() {
        StudentUserFeeStrategy strategy = new StudentUserFeeStrategy();
        BigDecimal fee = strategy.calculateFee(new BigDecimal("100000.00"));
        assertThat(fee).isEqualByComparingTo(new BigDecimal("1000.0000"));
    }

    @Test
    void vipUser_fee_isZero() {
        VipUserFeeStrategy strategy = new VipUserFeeStrategy();
        BigDecimal fee = strategy.calculateFee(new BigDecimal("100000.00"));
        assertThat(fee).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void normalStrategy_supportedType_isNormal() {
        assertThat(new NormalUserFeeStrategy().getSupportedUserType()).isEqualTo(UserType.NORMAL);
    }

    @Test
    void studentStrategy_supportedType_isStudent() {
        assertThat(new StudentUserFeeStrategy().getSupportedUserType()).isEqualTo(UserType.STUDENT);
    }

    @Test
    void vipStrategy_supportedType_isVip() {
        assertThat(new VipUserFeeStrategy().getSupportedUserType()).isEqualTo(UserType.VIP);
    }

    @Test
    void feeStrategyFactory_resolvesCorrectStrategy() {
        FeeStrategyFactory factory = new FeeStrategyFactory(
                java.util.List.of(new NormalUserFeeStrategy(), new StudentUserFeeStrategy(), new VipUserFeeStrategy())
        );
        assertThat(factory.getStrategy(UserType.VIP).calculateFee(new BigDecimal("100000")))
                .isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(factory.getStrategy(UserType.STUDENT).calculateFee(new BigDecimal("100000")))
                .isEqualByComparingTo(new BigDecimal("1000.00"));
        assertThat(factory.getStrategy(UserType.NORMAL).calculateFee(new BigDecimal("100000")))
                .isEqualByComparingTo(new BigDecimal("2000.00"));
    }
}
