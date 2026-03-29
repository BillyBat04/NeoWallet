package com.neowallet.transaction.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.neowallet.transaction.dto.request.CreateTransferRequest;
import com.neowallet.transaction.dto.response.TransactionResponse;
import com.neowallet.transaction.entity.OutboxEvent;
import com.neowallet.transaction.entity.TransactionRecord;
import com.neowallet.transaction.entity.enums.TransactionStatus;
import com.neowallet.transaction.event.WalletTransferFailedEvent;
import com.neowallet.transaction.event.WalletTransferSucceededEvent;
import com.neowallet.transaction.exception.TransactionNotFoundException;
import com.neowallet.transaction.repository.OutboxEventRepository;
import com.neowallet.transaction.repository.TransactionRecordRepository;
import com.neowallet.transaction.service.impl.TransactionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceImplTest {

    @Mock
    private TransactionRecordRepository transactionRecordRepository;

    @Mock
    private OutboxEventRepository outboxEventRepository;

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private TransactionServiceImpl transactionService;

    private CreateTransferRequest transferRequest;
    private TransactionRecord pendingRecord;

    @BeforeEach
    void setUp() {
        transferRequest = CreateTransferRequest.builder()
                .senderWalletId("wallet-sender")
                .receiverWalletId("wallet-receiver")
                .amount(new BigDecimal("100000.00"))
                .build();

        pendingRecord = TransactionRecord.builder()
                .id("tx-1")
                .senderWalletId("wallet-sender")
                .receiverWalletId("wallet-receiver")
                .amount(new BigDecimal("100000.00"))
                .requestedBy("kc-1")
                .idempotencyKey("idem-1")
                .status(TransactionStatus.PENDING)
                .build();
    }

    @Test
    void createTransfer_success() throws Exception {
        when(transactionRecordRepository.findByIdempotencyKey("idem-1")).thenReturn(Optional.empty());
        when(transactionRecordRepository.save(any(TransactionRecord.class))).thenReturn(pendingRecord);
        when(objectMapper.writeValueAsString(any())).thenReturn("{}");

        TransactionResponse response = transactionService.createTransfer(transferRequest, "kc-1", "idem-1");

        assertThat(response).isNotNull();
        assertThat(response.getStatus()).isEqualTo(TransactionStatus.PENDING);
        verify(outboxEventRepository).save(argThat(e -> e.getTopic().equals("transfer.requested")));
    }

    @Test
    void createTransfer_duplicateIdempotencyKey_returnsCached() {
        when(transactionRecordRepository.findByIdempotencyKey("idem-1")).thenReturn(Optional.of(pendingRecord));

        TransactionResponse response = transactionService.createTransfer(transferRequest, "kc-1", "idem-1");

        assertThat(response.getId()).isEqualTo("tx-1");
        verify(transactionRecordRepository, never()).save(any());
        verify(outboxEventRepository, never()).save(any());
    }

    @Test
    void getTransaction_found_success() {
        when(transactionRecordRepository.findById("tx-1")).thenReturn(Optional.of(pendingRecord));

        TransactionResponse response = transactionService.getTransaction("tx-1");

        assertThat(response.getId()).isEqualTo("tx-1");
    }

    @Test
    void getTransaction_notFound_throws() {
        when(transactionRecordRepository.findById(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transactionService.getTransaction("not-exist"))
                .isInstanceOf(TransactionNotFoundException.class);
    }

    @Test
    void handleTransferSucceeded_updatesStatusToCompleted() throws Exception {
        WalletTransferSucceededEvent event = new WalletTransferSucceededEvent();
        event.setTransactionId("tx-1");
        event.setSenderWalletId("wallet-sender");
        event.setReceiverWalletId("wallet-receiver");
        event.setAmount(new BigDecimal("100000.00"));
        event.setFee(new BigDecimal("2000.00"));
        event.setProcessedAt(LocalDateTime.now());

        when(transactionRecordRepository.findById("tx-1")).thenReturn(Optional.of(pendingRecord));
        when(transactionRecordRepository.save(any())).thenReturn(pendingRecord);
        when(objectMapper.writeValueAsString(any())).thenReturn("{}");

        transactionService.handleTransferSucceeded(event);

        assertThat(pendingRecord.getStatus()).isEqualTo(TransactionStatus.COMPLETED);
        verify(outboxEventRepository).save(argThat(e -> e.getTopic().equals("transaction.completed")));
    }

    @Test
    void handleTransferSucceeded_transactionNotFound_throws() {
        WalletTransferSucceededEvent event = new WalletTransferSucceededEvent();
        event.setTransactionId("not-exist");

        when(transactionRecordRepository.findById("not-exist")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transactionService.handleTransferSucceeded(event))
                .isInstanceOf(TransactionNotFoundException.class);
    }

    @Test
    void handleTransferFailed_updatesStatusToFailed() {
        WalletTransferFailedEvent event = new WalletTransferFailedEvent();
        event.setTransactionId("tx-1");
        event.setReason("Insufficient balance");
        event.setProcessedAt(LocalDateTime.now());

        when(transactionRecordRepository.findById("tx-1")).thenReturn(Optional.of(pendingRecord));

        transactionService.handleTransferFailed(event);

        assertThat(pendingRecord.getStatus()).isEqualTo(TransactionStatus.FAILED);
        assertThat(pendingRecord.getFailureReason()).isEqualTo("Insufficient balance");
        verify(transactionRecordRepository).save(pendingRecord);
    }

    @Test
    void handleTransferFailed_transactionNotFound_throws() {
        WalletTransferFailedEvent event = new WalletTransferFailedEvent();
        event.setTransactionId("not-exist");

        when(transactionRecordRepository.findById("not-exist")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transactionService.handleTransferFailed(event))
                .isInstanceOf(TransactionNotFoundException.class);
    }
}
