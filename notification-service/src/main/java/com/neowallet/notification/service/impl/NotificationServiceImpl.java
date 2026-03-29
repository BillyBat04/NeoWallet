package com.neowallet.notification.service.impl;

import com.neowallet.notification.event.TransactionCompletedEvent;
import com.neowallet.notification.provider.NotificationProvider;
import com.neowallet.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final List<NotificationProvider> providers;

    @Override
    public void handleTransactionCompleted(TransactionCompletedEvent event) {
        providers.forEach(provider -> provider.send(event));
        log.info("All notification channels dispatched for transaction {}", event.getTransactionId());
    }
}
