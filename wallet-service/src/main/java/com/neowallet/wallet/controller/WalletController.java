package com.neowallet.wallet.controller;

import com.neowallet.wallet.dto.request.CreateWalletRequest;
import com.neowallet.wallet.dto.response.WalletResponse;
import com.neowallet.wallet.service.WalletService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/wallets")
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;

    @PostMapping
    public ResponseEntity<WalletResponse> createWallet(@Valid @RequestBody CreateWalletRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(walletService.createWallet(request));
    }

    @GetMapping("/{walletId}")
    public ResponseEntity<WalletResponse> getWallet(@PathVariable String walletId) {
        return ResponseEntity.ok(walletService.getWallet(walletId));
    }

    @GetMapping
    public ResponseEntity<WalletResponse> getByCustomerId(@RequestParam String customerId) {
        return ResponseEntity.ok(walletService.getWalletByCustomerId(customerId));
    }

    @DeleteMapping("/{walletId}")
    public ResponseEntity<Void> deactivateWallet(@PathVariable String walletId) {
        walletService.deactivateWallet(walletId);
        return ResponseEntity.noContent().build();
    }
}
