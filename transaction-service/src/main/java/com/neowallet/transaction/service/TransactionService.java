package com.neowallet.transaction.service;

import com.neowallet.transaction.dto.request.CreateTransferRequest;
import com.neowallet.transaction.dto.response.TransactionResponse;
import com.neowallet.transaction.event.WalletTransferFailedEvent;
import com.neowallet.transaction.event.WalletTransferSucceededEvent;

public interface TransactionService {

    TransactionResponse createTransfer(CreateTransferRequest request, String requestedBy, String idempotencyKey);

    TransactionResponse getTransaction(String transactionId);

    void handleTransferSucceeded(WalletTransferSucceededEvent event);

    void handleTransferFailed(WalletTransferFailedEvent event);
}
