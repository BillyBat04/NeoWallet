package com.neowallet.gateway.controller;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;

import static org.assertj.core.api.Assertions.assertThat;

class FallbackControllerTest {

    private final FallbackController controller = new FallbackController();

    @Test
    void customerFallback_returnsServiceUnavailableMessage() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/fallback/customer").build());

        var body = controller.customerFallback(exchange).block();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(body).isNotNull();
        assertThat(body.get("error")).isEqualTo("SERVICE_UNAVAILABLE");
        assertThat(body.get("message")).contains("Customer Service");
    }

    @Test
    void walletFallback_returnsServiceUnavailableMessage() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/fallback/wallet").build());

        var body = controller.walletFallback(exchange).block();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(body).isNotNull();
        assertThat(body.get("message")).contains("Wallet Service");
    }

    @Test
    void transactionFallback_returnsServiceUnavailableMessage() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/fallback/transaction").build());

        var body = controller.transactionFallback(exchange).block();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(body).isNotNull();
        assertThat(body.get("message")).contains("Transaction Service");
    }
}