package com.neowallet.notification.controller;

import com.neowallet.notification.document.NotificationLog;
import com.neowallet.notification.repository.NotificationLogRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationControllerTest {

    @Mock
    private NotificationLogRepository notificationLogRepository;

    @InjectMocks
    private NotificationController notificationController;

    @Test
    void getNotifications_returnsRepositoryData() {
        NotificationLog log = NotificationLog.builder().id("log-1").transactionId("tx-1").channel("EMAIL").build();
        when(notificationLogRepository.findAll()).thenReturn(List.of(log));

        ResponseEntity<List<NotificationLog>> result = notificationController.getNotifications();

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(result.getBody()).containsExactly(log);
    }
}
