package com.neowallet.gateway.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Map;

@RestController
@RequestMapping("/fallback")
public class FallbackController {

    @RequestMapping("/customer")
    public Mono<Map<String, String>> customerFallback(ServerWebExchange exchange) {
        exchange.getResponse().setStatusCode(HttpStatus.SERVICE_UNAVAILABLE);
        return Mono.just(Map.of(
                "error", "SERVICE_UNAVAILABLE",
                "message", "Customer Service is temporarily unavailable. Please try again later."
        ));
    }

    @RequestMapping("/wallet")
    public Mono<Map<String, String>> walletFallback(ServerWebExchange exchange) {
        exchange.getResponse().setStatusCode(HttpStatus.SERVICE_UNAVAILABLE);
        return Mono.just(Map.of(
                "error", "SERVICE_UNAVAILABLE",
                "message", "Wallet Service is temporarily unavailable. Please try again later."
        ));
    }

    @RequestMapping("/transaction")
    public Mono<Map<String, String>> transactionFallback(ServerWebExchange exchange) {
        exchange.getResponse().setStatusCode(HttpStatus.SERVICE_UNAVAILABLE);
        return Mono.just(Map.of(
                "error", "SERVICE_UNAVAILABLE",
                "message", "Transaction Service is temporarily unavailable. Please try again later."
        ));
    }
}
