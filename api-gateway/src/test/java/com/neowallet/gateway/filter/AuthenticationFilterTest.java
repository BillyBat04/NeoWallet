package com.neowallet.gateway.filter;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class AuthenticationFilterTest {

    private final AuthenticationFilter filter = new AuthenticationFilter();

    @Test
    void filter_addsUserHeaderWhenAuthenticated() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/v1/wallets/1").build());
        AtomicReference<ServerWebExchange> forwardedExchange = new AtomicReference<>();

        Jwt jwt = new Jwt("token", null, null, Map.of("alg", "none"), Map.of("sub", "user-123"));
        TestingAuthenticationToken authentication = new TestingAuthenticationToken(jwt, null);
        authentication.setAuthenticated(true);

        Mono<Void> result = filter.filter(exchange, chainExchange -> {
            forwardedExchange.set(chainExchange);
            return Mono.empty();
        }).contextWrite(ReactiveSecurityContextHolder.withAuthentication(authentication));

        result.block();
        assertThat(forwardedExchange.get()).isNotNull();
        assertThat(forwardedExchange.get().getRequest().getHeaders().getFirst("X-User-Id")).isEqualTo("user-123");
    }

    @Test
    void filter_withoutSecurityContext_passesThroughRequest() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/v1/customers/me").build());
        AtomicReference<ServerWebExchange> forwardedExchange = new AtomicReference<>();

        Mono<Void> result = filter.filter(exchange, chainExchange -> {
            forwardedExchange.set(chainExchange);
            return Mono.empty();
        });

        result.block();
        assertThat(forwardedExchange.get()).isNotNull();
        assertThat(forwardedExchange.get().getRequest().getHeaders().containsKey("X-User-Id")).isFalse();
    }

    @Test
    void getOrder_returnsExpectedPriority() {
        assertThat(filter.getOrder()).isEqualTo(-100);
    }
}