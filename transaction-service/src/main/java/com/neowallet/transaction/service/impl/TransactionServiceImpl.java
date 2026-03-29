package com.neowallet.transaction.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.neowallet.transaction.dto.request.CreateTransferRequest;
import com.neowallet.transaction.dto.response.TransactionResponse;
import com.neowallet.transaction.entity.OutboxEvent;
import com.neowallet.transaction.entity.TransactionRecord;
import com.neowallet.transaction.entity.enums.OutboxStatus;
import com.neowallet.transaction.entity.enums.TransactionStatus;
import com.neowallet.transaction.event.TransactionCompletedEvent;
import com.neowallet.transaction.event.TransferRequestedEvent;
import com.neowallet.transaction.event.WalletTransferFailedEvent;
import com.neowallet.transaction.event.WalletTransferSucceededEvent;
import com.neowallet.transaction.exception.TransactionNotFoundException;
import com.neowallet.transaction.repository.OutboxEventRepository;
import com.neowallet.transaction.repository.TransactionRecordRepository;
import com.neowallet.transaction.service.TransactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class TransactionServiceImpl implements TransactionService {

    private final TransactionRecordRepository transactionRecordRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public TransactionResponse createTransfer(CreateTransferRequest request, String requestedBy, String idempotencyKey) {
        Optional<TransactionRecord> existing = transactionRecordRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return toResponse(existing.get());
        }

        TransactionRecord record = TransactionRecord.builder()
                .senderWalletId(request.getSenderWalletId())
                .receiverWalletId(request.getReceiverWalletId())
                .amount(request.getAmount())
                .requestedBy(requestedBy)
                .idempotencyKey(idempotencyKey)
                .status(TransactionStatus.PENDING)
                .build();

        transactionRecordRepository.save(record);

        TransferRequestedEvent event = TransferRequestedEvent.builder()
                .transactionId(record.getId())
                .senderWalletId(record.getSenderWalletId())
                .receiverWalletId(record.getReceiverWalletId())
                .amount(record.getAmount())
                .idempotencyKey(record.getIdempotencyKey())
                .requestedAt(LocalDateTime.now())
                .build();

        saveOutbox("transfer.requested", record.getId(), event);
        return toResponse(record);
    }

    @Override
    @Transactional(readOnly = true)
    public TransactionResponse getTransaction(String transactionId) {
        TransactionRecord record = transactionRecordRepository.findById(transactionId)
                .orElseThrow(() -> new TransactionNotFoundException("Transaction not found: " + transactionId));
        return toResponse(record);
    }

    @Override
    @Transactional
    public void handleTransferSucceeded(WalletTransferSucceededEvent event) {
        TransactionRecord record = transactionRecordRepository.findById(event.getTransactionId())
                .orElseThrow(() -> new TransactionNotFoundException("Transaction not found: " + event.getTransactionId()));
        record.setStatus(TransactionStatus.COMPLETED);
        record.setFailureReason(null);
        transactionRecordRepository.save(record);

        TransactionCompletedEvent completedEvent = TransactionCompletedEvent.builder()
                .transactionId(record.getId())
                .senderWalletId(record.getSenderWalletId())
                .receiverWalletId(record.getReceiverWalletId())
                .amount(record.getAmount())
                .completedAt(LocalDateTime.now())
                .build();

        saveOutbox("transaction.completed", record.getId(), completedEvent);
    }

    @Override
    @Transactional
    public void handleTransferFailed(WalletTransferFailedEvent event) {
        TransactionRecord record = transactionRecordRepository.findById(event.getTransactionId())
                .orElseThrow(() -> new TransactionNotFoundException("Transaction not found: " + event.getTransactionId()));
        record.setStatus(TransactionStatus.FAILED);
        record.setFailureReason(event.getReason());
        transactionRecordRepository.save(record);
    }

    private void saveOutbox(String topic, String aggregateId, Object event) {
        try {
            outboxEventRepository.save(OutboxEvent.builder()
                    .topic(topic)
                    .aggregateId(aggregateId)
                    .eventType(event.getClass().getName())
                    .payload(objectMapper.writeValueAsString(event))
                    .status(OutboxStatus.PENDING)
                    .build());
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to persist outbox event", ex);
        }
    }

    private TransactionResponse toResponse(TransactionRecord record) {
        return TransactionResponse.builder()
                .id(record.getId())
                .senderWalletId(record.getSenderWalletId())
                .receiverWalletId(record.getReceiverWalletId())
                .amount(record.getAmount())
                .requestedBy(record.getRequestedBy())
                .idempotencyKey(record.getIdempotencyKey())
                .status(record.getStatus())
                .failureReason(record.getFailureReason())
                .createdAt(record.getCreatedAt())
                .updatedAt(record.getUpdatedAt())
                .build();
    }
}
