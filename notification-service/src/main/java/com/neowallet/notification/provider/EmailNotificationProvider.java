package com.neowallet.notification.provider;

import com.neowallet.notification.document.NotificationLog;
import com.neowallet.notification.enums.NotificationChannel;
import com.neowallet.notification.event.TransactionCompletedEvent;
import com.neowallet.notification.repository.NotificationLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class EmailNotificationProvider implements NotificationProvider {

    private final NotificationLogRepository notificationLogRepository;

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.EMAIL;
    }

    @Override
    public void send(TransactionCompletedEvent event) {
        NotificationLog entry = NotificationLog.builder()
                .transactionId(event.getTransactionId())
                .senderWalletId(event.getSenderWalletId())
                .receiverWalletId(event.getReceiverWalletId())
                .amount(event.getAmount())
                .channel(NotificationChannel.EMAIL.name())
                .content("Transfer confirmation for transaction " + event.getTransactionId())
                .sentAt(LocalDateTime.now())
                .build();
        notificationLogRepository.save(entry);
        log.info("Email notification dispatched for transaction {}", event.getTransactionId());
    }
}
