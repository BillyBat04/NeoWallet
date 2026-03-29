package com.neowallet.notification.provider;

import com.neowallet.notification.document.NotificationLog;
import com.neowallet.notification.enums.NotificationChannel;
import com.neowallet.notification.event.TransactionCompletedEvent;
import com.neowallet.notification.repository.NotificationLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class BalanceChangeNotificationProvider implements NotificationProvider {

    private final NotificationLogRepository notificationLogRepository;

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.BALANCE_CHANGE;
    }

    @Override
    public void send(TransactionCompletedEvent event) {
        NotificationLog entry = NotificationLog.builder()
                .transactionId(event.getTransactionId())
                .senderWalletId(event.getSenderWalletId())
                .receiverWalletId(event.getReceiverWalletId())
                .amount(event.getAmount())
                .channel(NotificationChannel.BALANCE_CHANGE.name())
                .content("Transaction " + event.getTransactionId() + " completed. Amount: " + event.getAmount())
                .sentAt(LocalDateTime.now())
                .build();
        notificationLogRepository.save(entry);
    }
}
