package com.neowallet.notification.service;

import com.neowallet.notification.event.TransactionCompletedEvent;

public interface NotificationService {

    void handleTransactionCompleted(TransactionCompletedEvent event);
}
