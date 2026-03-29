package com.neowallet.wallet.controller;

import com.neowallet.wallet.dto.request.CreateWalletRequest;
import com.neowallet.wallet.dto.response.WalletResponse;
import com.neowallet.wallet.entity.enums.UserType;
import com.neowallet.wallet.service.WalletService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WalletControllerTest {

    @Mock
    private WalletService walletService;

    @InjectMocks
    private WalletController walletController;

    @Test
    void createWallet_returnsCreatedResponse() {
        CreateWalletRequest request = CreateWalletRequest.builder()
                .customerId("cust-1")
                .initialBalance(new BigDecimal("200000.00"))
                .userType(UserType.NORMAL)
                .build();
        WalletResponse response = WalletResponse.builder().id("wallet-1").customerId("cust-1").build();
        when(walletService.createWallet(any(CreateWalletRequest.class))).thenReturn(response);

        ResponseEntity<WalletResponse> result = walletController.createWallet(request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(result.getBody()).isEqualTo(response);
    }

    @Test
    void getWallet_returnsServiceResponse() {
        WalletResponse response = WalletResponse.builder().id("wallet-1").build();
        when(walletService.getWallet("wallet-1")).thenReturn(response);

        ResponseEntity<WalletResponse> result = walletController.getWallet("wallet-1");

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(result.getBody()).isEqualTo(response);
    }

    @Test
    void getByCustomerId_returnsServiceResponse() {
        WalletResponse response = WalletResponse.builder().id("wallet-1").customerId("cust-1").build();
        when(walletService.getWalletByCustomerId("cust-1")).thenReturn(response);

        ResponseEntity<WalletResponse> result = walletController.getByCustomerId("cust-1");

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(result.getBody()).isEqualTo(response);
    }

    @Test
    void deactivateWallet_returnsNoContent() {
        ResponseEntity<Void> result = walletController.deactivateWallet("wallet-1");

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(walletService).deactivateWallet("wallet-1");
    }
}
