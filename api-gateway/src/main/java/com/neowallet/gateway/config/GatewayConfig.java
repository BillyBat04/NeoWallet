package com.neowallet.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayConfig {

    @Value("${routes.customer-service}")
    private String customerServiceUrl;

    @Value("${routes.wallet-service}")
    private String walletServiceUrl;

    @Value("${routes.transaction-service}")
    private String transactionServiceUrl;

    @Bean
    public RouteLocator routeLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("customer-service", r -> r
                        .path("/api/v1/customers/**")
                        .filters(f -> f
                                .circuitBreaker(c -> c
                                        .setName("customerServiceCB")
                                        .setFallbackUri("forward:/fallback/customer"))
                                .retry(3))
                        .uri(customerServiceUrl))

                .route("wallet-service", r -> r
                        .path("/api/v1/wallets/**")
                        .filters(f -> f
                                .circuitBreaker(c -> c
                                        .setName("walletServiceCB")
                                        .setFallbackUri("forward:/fallback/wallet"))
                                .retry(retryConfig -> retryConfig.setRetries(2)))
                        .uri(walletServiceUrl))

                .route("transaction-service", r -> r
                        .path("/api/v1/transactions/**")
                        .filters(f -> f
                                .circuitBreaker(c -> c
                                        .setName("transactionServiceCB")
                                        .setFallbackUri("forward:/fallback/transaction")))
                        .uri(transactionServiceUrl))

                .build();
    }
}
