package com.neowallet.wallet.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.neowallet.wallet.dto.request.CreateWalletRequest;
import com.neowallet.wallet.dto.response.WalletResponse;
import com.neowallet.wallet.entity.OutboxEvent;
import com.neowallet.wallet.entity.Wallet;
import com.neowallet.wallet.entity.enums.OutboxStatus;
import com.neowallet.wallet.entity.enums.WalletStatus;
import com.neowallet.wallet.event.TransferRequestedEvent;
import com.neowallet.wallet.event.WalletTransferFailedEvent;
import com.neowallet.wallet.event.WalletTransferSucceededEvent;
import com.neowallet.wallet.exception.DuplicateWalletException;
import com.neowallet.wallet.exception.InsufficientBalanceException;
import com.neowallet.wallet.exception.WalletNotFoundException;
import com.neowallet.wallet.repository.OutboxEventRepository;
import com.neowallet.wallet.repository.WalletRepository;
import com.neowallet.wallet.service.WalletService;
import com.neowallet.wallet.strategy.FeeStrategyFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class WalletServiceImpl implements WalletService {

    private static final BigDecimal MINIMUM_BALANCE = new BigDecimal("50000.00");
    private static final long IDEMPOTENCY_TTL_HOURS = 24L;

    private final WalletRepository walletRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final StringRedisTemplate stringRedisTemplate;
    private final FeeStrategyFactory feeStrategyFactory;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public WalletResponse createWallet(CreateWalletRequest request) {
        if (walletRepository.existsByCustomerId(request.getCustomerId())) {
            throw new DuplicateWalletException("Wallet already exists for customer: " + request.getCustomerId());
        }

        Wallet wallet = Wallet.builder()
                .customerId(request.getCustomerId())
                .balance(request.getInitialBalance())
                .userType(request.getUserType())
                .build();

        walletRepository.save(wallet);
        return toResponse(wallet);
    }

    @Override
    @Transactional(readOnly = true)
    public WalletResponse getWallet(String walletId) {
        return toResponse(getActiveWallet(walletId));
    }

    @Override
    @Transactional(readOnly = true)
    public WalletResponse getWalletByCustomerId(String customerId) {
        Wallet wallet = walletRepository.findByCustomerId(customerId)
                .filter(found -> found.getStatus() == WalletStatus.ACTIVE)
                .orElseThrow(() -> new WalletNotFoundException("Wallet not found for customer: " + customerId));
        return toResponse(wallet);
    }

    @Override
    @Transactional
    public void deactivateWallet(String walletId) {
        Wallet wallet = getActiveWallet(walletId);
        wallet.setStatus(WalletStatus.INACTIVE);
        walletRepository.save(wallet);
    }

    @Override
    @Transactional
    public void processTransferRequested(TransferRequestedEvent event) {
        String redisKey = "wallet:transfer:" + event.getIdempotencyKey();
        Boolean accepted = stringRedisTemplate.opsForValue().setIfAbsent(redisKey, event.getTransactionId(), IDEMPOTENCY_TTL_HOURS, TimeUnit.HOURS);
        if (Boolean.FALSE.equals(accepted)) {
            String transactionId = stringRedisTemplate.opsForValue().get(redisKey);
            if (event.getTransactionId().equals(transactionId)) {
                return;
            }
            throw new IllegalStateException("Idempotency key already used for another transaction");
        }

        try {
            Wallet senderWallet = getLockedWallet(event.getSenderWalletId());
            Wallet receiverWallet = getLockedWallet(event.getReceiverWalletId());

            BigDecimal fee = feeStrategyFactory.getStrategy(senderWallet.getUserType()).calculateFee(event.getAmount());
            BigDecimal debitAmount = event.getAmount().add(fee);
            BigDecimal remainingBalance = senderWallet.getBalance().subtract(debitAmount);

            if (remainingBalance.compareTo(MINIMUM_BALANCE) < 0) {
                throw new InsufficientBalanceException("Minimum balance rule violated");
            }

            senderWallet.setBalance(remainingBalance);
            senderWallet.setHoldBalance(senderWallet.getHoldBalance().add(debitAmount));
            walletRepository.save(senderWallet);

            receiverWallet.setBalance(receiverWallet.getBalance().add(event.getAmount()));
            walletRepository.save(receiverWallet);

            senderWallet.setHoldBalance(senderWallet.getHoldBalance().subtract(debitAmount));
            walletRepository.save(senderWallet);

            WalletTransferSucceededEvent successEvent = WalletTransferSucceededEvent.builder()
                    .transactionId(event.getTransactionId())
                    .senderWalletId(senderWallet.getId())
                    .receiverWalletId(receiverWallet.getId())
                    .amount(event.getAmount())
                    .fee(fee)
                    .processedAt(LocalDateTime.now())
                    .build();

            saveOutbox("wallet.transfer.succeeded", event.getTransactionId(), successEvent);
        } catch (Exception ex) {
            log.warn("Transfer failed for transaction {}", event.getTransactionId(), ex);
            WalletTransferFailedEvent failedEvent = WalletTransferFailedEvent.builder()
                    .transactionId(event.getTransactionId())
                    .senderWalletId(event.getSenderWalletId())
                    .receiverWalletId(event.getReceiverWalletId())
                    .reason(ex.getMessage())
                    .processedAt(LocalDateTime.now())
                    .build();
            saveOutbox("wallet.transfer.failed", event.getTransactionId(), failedEvent);
        }
    }

    private Wallet getActiveWallet(String walletId) {
        return walletRepository.findByIdAndStatus(walletId, WalletStatus.ACTIVE)
                .orElseThrow(() -> new WalletNotFoundException("Wallet not found: " + walletId));
    }

    private Wallet getLockedWallet(String walletId) {
        return walletRepository.findByIdForUpdate(walletId)
                .orElseThrow(() -> new WalletNotFoundException("Wallet not found: " + walletId));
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

    private WalletResponse toResponse(Wallet wallet) {
        return WalletResponse.builder()
                .id(wallet.getId())
                .customerId(wallet.getCustomerId())
                .balance(wallet.getBalance())
                .holdBalance(wallet.getHoldBalance())
                .userType(wallet.getUserType())
                .status(wallet.getStatus())
                .createdAt(wallet.getCreatedAt())
                .updatedAt(wallet.getUpdatedAt())
                .build();
    }
}
