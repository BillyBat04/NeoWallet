package com.neowallet.notification.provider;

import com.neowallet.notification.document.NotificationLog;
import com.neowallet.notification.enums.NotificationChannel;
import com.neowallet.notification.event.TransactionCompletedEvent;
import com.neowallet.notification.repository.NotificationLogRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class NotificationProviderTest {

    @Mock
    private NotificationLogRepository notificationLogRepository;

    @InjectMocks
    private BalanceChangeNotificationProvider balanceChangeProvider;

    @InjectMocks
    private EmailNotificationProvider emailProvider;

    @InjectMocks
    private SmsNotificationProvider smsProvider;

    private TransactionCompletedEvent buildEvent() {
        TransactionCompletedEvent event = new TransactionCompletedEvent();
        event.setTransactionId("tx-1");
        event.setSenderWalletId("wallet-sender");
        event.setReceiverWalletId("wallet-receiver");
        event.setAmount(new BigDecimal("100000.00"));
        event.setCompletedAt(LocalDateTime.now());
        return event;
    }

    @Test
    void balanceChangeProvider_channel_isBalanceChange() {
        assertThat(balanceChangeProvider.channel()).isEqualTo(NotificationChannel.BALANCE_CHANGE);
    }

    @Test
    void balanceChangeProvider_send_savesLog() {
        TransactionCompletedEvent event = buildEvent();
        balanceChangeProvider.send(event);

        ArgumentCaptor<NotificationLog> captor = ArgumentCaptor.forClass(NotificationLog.class);
        verify(notificationLogRepository).save(captor.capture());
        NotificationLog log = captor.getValue();
        assertThat(log.getChannel()).isEqualTo(NotificationChannel.BALANCE_CHANGE.name());
        assertThat(log.getTransactionId()).isEqualTo("tx-1");
        assertThat(log.getAmount()).isEqualByComparingTo(new BigDecimal("100000.00"));
    }

    @Test
    void emailProvider_channel_isEmail() {
        assertThat(emailProvider.channel()).isEqualTo(NotificationChannel.EMAIL);
    }

    @Test
    void emailProvider_send_savesLog() {
        TransactionCompletedEvent event = buildEvent();
        emailProvider.send(event);

        ArgumentCaptor<NotificationLog> captor = ArgumentCaptor.forClass(NotificationLog.class);
        verify(notificationLogRepository).save(captor.capture());
        assertThat(captor.getValue().getChannel()).isEqualTo(NotificationChannel.EMAIL.name());
    }

    @Test
    void smsProvider_channel_isSms() {
        assertThat(smsProvider.channel()).isEqualTo(NotificationChannel.SMS);
    }

    @Test
    void smsProvider_send_savesLog() {
        TransactionCompletedEvent event = buildEvent();
        smsProvider.send(event);

        ArgumentCaptor<NotificationLog> captor = ArgumentCaptor.forClass(NotificationLog.class);
        verify(notificationLogRepository).save(captor.capture());
        assertThat(captor.getValue().getChannel()).isEqualTo(NotificationChannel.SMS.name());
    }
}
