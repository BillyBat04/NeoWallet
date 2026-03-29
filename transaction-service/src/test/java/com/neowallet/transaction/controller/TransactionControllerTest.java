package com.neowallet.transaction.controller;

import com.neowallet.transaction.dto.request.CreateTransferRequest;
import com.neowallet.transaction.dto.response.TransactionResponse;
import com.neowallet.transaction.service.TransactionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionControllerTest {

    @Mock
    private TransactionService transactionService;

    @InjectMocks
    private TransactionController transactionController;

    @Test
    void createTransfer_returnsCreatedResponse() {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").claim("sub", "kc-1").build();
        CreateTransferRequest request = CreateTransferRequest.builder()
                .senderWalletId("wallet-a")
                .receiverWalletId("wallet-b")
                .amount(new BigDecimal("100000.00"))
                .build();
        TransactionResponse response = TransactionResponse.builder().id("tx-1").build();
        when(transactionService.createTransfer(any(CreateTransferRequest.class), eq("kc-1"), eq("idem-1"))).thenReturn(response);

        ResponseEntity<TransactionResponse> result = transactionController.createTransfer(jwt, "idem-1", request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(result.getBody()).isEqualTo(response);
    }

    @Test
    void getTransaction_returnsServiceResponse() {
        TransactionResponse response = TransactionResponse.builder().id("tx-1").build();
        when(transactionService.getTransaction("tx-1")).thenReturn(response);

        ResponseEntity<TransactionResponse> result = transactionController.getTransaction("tx-1");

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(result.getBody()).isEqualTo(response);
    }
}
