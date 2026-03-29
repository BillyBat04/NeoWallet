package com.neowallet.wallet.service;

import com.neowallet.wallet.dto.request.CreateWalletRequest;
import com.neowallet.wallet.dto.response.WalletResponse;
import com.neowallet.wallet.event.TransferRequestedEvent;

public interface WalletService {

    WalletResponse createWallet(CreateWalletRequest request);

    WalletResponse getWallet(String walletId);

    WalletResponse getWalletByCustomerId(String customerId);

    void deactivateWallet(String walletId);

    void processTransferRequested(TransferRequestedEvent event);
}
