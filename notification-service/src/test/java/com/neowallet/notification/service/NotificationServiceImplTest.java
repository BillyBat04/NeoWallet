package com.neowallet.notification.service;

import com.neowallet.notification.event.TransactionCompletedEvent;
import com.neowallet.notification.provider.NotificationProvider;
import com.neowallet.notification.service.impl.NotificationServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

    @Test
    void handleTransactionCompleted_dispatchesAllProviders() {
        TransactionCompletedEvent event = new TransactionCompletedEvent();
        event.setTransactionId("tx-1");
        event.setSenderWalletId("wallet-sender");
        event.setReceiverWalletId("wallet-receiver");
        event.setAmount(new BigDecimal("100000.00"));
        event.setCompletedAt(LocalDateTime.now());

        NotificationProvider p1 = mock(NotificationProvider.class);
        NotificationProvider p2 = mock(NotificationProvider.class);

        NotificationServiceImpl service = new NotificationServiceImpl(List.of(p1, p2));
        service.handleTransactionCompleted(event);

        verify(p1).send(event);
        verify(p2).send(event);
    }

    @Test
    void handleTransactionCompleted_emptyProviders_noError() {
        TransactionCompletedEvent event = new TransactionCompletedEvent();
        event.setTransactionId("tx-2");
        event.setAmount(new BigDecimal("50000.00"));
        event.setCompletedAt(LocalDateTime.now());

        NotificationServiceImpl service = new NotificationServiceImpl(List.of());
        service.handleTransactionCompleted(event);
    }
}
