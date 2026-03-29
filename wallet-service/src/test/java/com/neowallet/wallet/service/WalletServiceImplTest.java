package com.neowallet.wallet.service;

import com.neowallet.wallet.dto.request.CreateWalletRequest;
import com.neowallet.wallet.dto.response.WalletResponse;
import com.neowallet.wallet.entity.Wallet;
import com.neowallet.wallet.entity.enums.UserType;
import com.neowallet.wallet.entity.enums.WalletStatus;
import com.neowallet.wallet.event.TransferRequestedEvent;
import com.neowallet.wallet.exception.DuplicateWalletException;
import com.neowallet.wallet.exception.InsufficientBalanceException;
import com.neowallet.wallet.exception.WalletNotFoundException;
import com.neowallet.wallet.repository.OutboxEventRepository;
import com.neowallet.wallet.repository.WalletRepository;
import com.neowallet.wallet.service.impl.WalletServiceImpl;
import com.neowallet.wallet.strategy.FeeStrategyFactory;
import com.neowallet.wallet.strategy.FeeCalculationStrategy;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WalletServiceImplTest {

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private OutboxEventRepository outboxEventRepository;

    @Mock
    private StringRedisTemplate stringRedisTemplate;

    @Mock
    private FeeStrategyFactory feeStrategyFactory;

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private WalletServiceImpl walletService;

    private Wallet senderWallet;
    private Wallet receiverWallet;

    @BeforeEach
    void setUp() {
        senderWallet = Wallet.builder()
                .id("wallet-sender")
                .customerId("cust-1")
                .balance(new BigDecimal("1000000.00"))
                .holdBalance(BigDecimal.ZERO)
                .userType(UserType.NORMAL)
                .status(WalletStatus.ACTIVE)
                .build();

        receiverWallet = Wallet.builder()
                .id("wallet-receiver")
                .customerId("cust-2")
                .balance(new BigDecimal("500000.00"))
                .holdBalance(BigDecimal.ZERO)
                .userType(UserType.NORMAL)
                .status(WalletStatus.ACTIVE)
                .build();
    }

    @Test
    void createWallet_success() {
        CreateWalletRequest request = CreateWalletRequest.builder()
                .customerId("cust-1")
                .initialBalance(new BigDecimal("200000.00"))
                .userType(UserType.NORMAL)
                .build();

        when(walletRepository.existsByCustomerId("cust-1")).thenReturn(false);
        when(walletRepository.save(any(Wallet.class))).thenReturn(senderWallet);

        WalletResponse response = walletService.createWallet(request);

        assertThat(response).isNotNull();
        verify(walletRepository).save(any(Wallet.class));
    }

    @Test
    void createWallet_duplicate_throws() {
        CreateWalletRequest request = CreateWalletRequest.builder()
                .customerId("cust-1")
                .initialBalance(new BigDecimal("200000.00"))
                .userType(UserType.NORMAL)
                .build();

        when(walletRepository.existsByCustomerId("cust-1")).thenReturn(true);

        assertThatThrownBy(() -> walletService.createWallet(request))
                .isInstanceOf(DuplicateWalletException.class)
                .hasMessageContaining("Wallet already exists");

        verify(walletRepository, never()).save(any());
    }

    @Test
    void getWallet_active_success() {
        when(walletRepository.findByIdAndStatus("wallet-sender", WalletStatus.ACTIVE))
                .thenReturn(Optional.of(senderWallet));

        WalletResponse response = walletService.getWallet("wallet-sender");

        assertThat(response.getId()).isEqualTo("wallet-sender");
    }

    @Test
    void getWallet_notFound_throws() {
        when(walletRepository.findByIdAndStatus(anyString(), any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> walletService.getWallet("not-exist"))
                .isInstanceOf(WalletNotFoundException.class);
    }

    @Test
    void deactivateWallet_success() {
        when(walletRepository.findByIdAndStatus("wallet-sender", WalletStatus.ACTIVE))
                .thenReturn(Optional.of(senderWallet));

        walletService.deactivateWallet("wallet-sender");

        assertThat(senderWallet.getStatus()).isEqualTo(WalletStatus.INACTIVE);
        verify(walletRepository).save(senderWallet);
    }

    @Test
    @SuppressWarnings("unchecked")
    void processTransferRequested_success() throws Exception {
        TransferRequestedEvent event = TransferRequestedEvent.builder()
                .transactionId("tx-1")
                .senderWalletId("wallet-sender")
                .receiverWalletId("wallet-receiver")
                .amount(new BigDecimal("100000.00"))
                .idempotencyKey("idem-key-1")
                .build();

        FeeCalculationStrategy strategy = mock(FeeCalculationStrategy.class);
        when(strategy.calculateFee(any())).thenReturn(new BigDecimal("2000.00"));

        ValueOperations<String, String> valueOps = mock(ValueOperations.class);
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.setIfAbsent(anyString(), anyString(), anyLong(), any(TimeUnit.class))).thenReturn(true);
        when(walletRepository.findByIdForUpdate("wallet-sender")).thenReturn(Optional.of(senderWallet));
        when(walletRepository.findByIdForUpdate("wallet-receiver")).thenReturn(Optional.of(receiverWallet));
        when(feeStrategyFactory.getStrategy(UserType.NORMAL)).thenReturn(strategy);
        when(objectMapper.writeValueAsString(any())).thenReturn("{}");

        walletService.processTransferRequested(event);

        verify(walletRepository, times(3)).save(any(Wallet.class));
        verify(outboxEventRepository).save(any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void processTransferRequested_insufficientBalance_publishesFailed() throws Exception {
        senderWallet = Wallet.builder()
                .id("wallet-sender")
                .customerId("cust-1")
                .balance(new BigDecimal("60000.00"))
                .holdBalance(BigDecimal.ZERO)
                .userType(UserType.NORMAL)
                .status(WalletStatus.ACTIVE)
                .build();

        TransferRequestedEvent event = TransferRequestedEvent.builder()
                .transactionId("tx-2")
                .senderWalletId("wallet-sender")
                .receiverWalletId("wallet-receiver")
                .amount(new BigDecimal("50000.00"))
                .idempotencyKey("idem-key-2")
                .build();

        FeeCalculationStrategy strategy = mock(FeeCalculationStrategy.class);
        when(strategy.calculateFee(any())).thenReturn(new BigDecimal("1000.00"));

        ValueOperations<String, String> valueOps = mock(ValueOperations.class);
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.setIfAbsent(anyString(), anyString(), anyLong(), any(TimeUnit.class))).thenReturn(true);
        when(walletRepository.findByIdForUpdate("wallet-sender")).thenReturn(Optional.of(senderWallet));
        when(walletRepository.findByIdForUpdate("wallet-receiver")).thenReturn(Optional.of(receiverWallet));
        when(feeStrategyFactory.getStrategy(UserType.NORMAL)).thenReturn(strategy);
        when(objectMapper.writeValueAsString(any())).thenReturn("{}");

        walletService.processTransferRequested(event);

        verify(outboxEventRepository).save(argThat(e -> e.getTopic().equals("wallet.transfer.failed")));
    }

    @Test
    @SuppressWarnings("unchecked")
    void processTransferRequested_duplicateIdempotencyKey_sameTransaction_silentReturn() {
        TransferRequestedEvent event = TransferRequestedEvent.builder()
                .transactionId("tx-3")
                .senderWalletId("wallet-sender")
                .receiverWalletId("wallet-receiver")
                .amount(new BigDecimal("100000.00"))
                .idempotencyKey("idem-key-3")
                .build();

        ValueOperations<String, String> valueOps = mock(ValueOperations.class);
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.setIfAbsent(anyString(), anyString(), anyLong(), any(TimeUnit.class))).thenReturn(false);
        when(valueOps.get(anyString())).thenReturn("tx-3");

        walletService.processTransferRequested(event);

        verify(walletRepository, never()).findByIdForUpdate(anyString());
    }
}
