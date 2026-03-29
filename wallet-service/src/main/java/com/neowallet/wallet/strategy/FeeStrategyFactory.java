package com.neowallet.wallet.strategy;

import com.neowallet.wallet.entity.enums.UserType;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class FeeStrategyFactory {

    private final Map<UserType, FeeCalculationStrategy> strategies = new EnumMap<>(UserType.class);

    public FeeStrategyFactory(List<FeeCalculationStrategy> strategyList) {
        for (FeeCalculationStrategy strategy : strategyList) {
            strategies.put(strategy.getSupportedUserType(), strategy);
        }
    }

    public FeeCalculationStrategy getStrategy(UserType userType) {
        return strategies.getOrDefault(userType, strategies.get(UserType.NORMAL));
    }
}
