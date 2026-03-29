package com.neowallet.notification.provider;

import com.neowallet.notification.enums.NotificationChannel;
import com.neowallet.notification.event.TransactionCompletedEvent;

public interface NotificationProvider {

    NotificationChannel channel();

    void send(TransactionCompletedEvent event);
}
