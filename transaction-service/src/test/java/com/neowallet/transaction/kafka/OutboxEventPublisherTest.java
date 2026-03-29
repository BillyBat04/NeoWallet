package com.neowallet.transaction.kafka;

import com.neowallet.transaction.entity.OutboxEvent;
import com.neowallet.transaction.entity.enums.OutboxStatus;
import com.neowallet.transaction.repository.OutboxEventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OutboxEventPublisherTest {

    @Mock
    OutboxEventRepository outboxEventRepository;

    @Mock
    KafkaTemplate<String, String> kafkaTemplate;

    @InjectMocks
    OutboxEventPublisher outboxEventPublisher;

    @Test
    @SuppressWarnings("unchecked")
    void publishPendingEvents_success_setsStatusPublishedAndTimestamp() {
        OutboxEvent event = OutboxEvent.builder()
                .id("evt-1")
                .topic("transaction.completed")
                .aggregateId("tx-1")
                .payload("{\"transactionId\":\"tx-1\"}")
                .status(OutboxStatus.PENDING)
                .build();

        when(outboxEventRepository.findTop100ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING))
                .thenReturn(List.of(event));
        when(kafkaTemplate.send("transaction.completed", "tx-1", "{\"transactionId\":\"tx-1\"}"))
                .thenReturn(CompletableFuture.completedFuture(null));

        outboxEventPublisher.publishPendingEvents();

        assertThat(event.getStatus()).isEqualTo(OutboxStatus.PUBLISHED);
        assertThat(event.getPublishedAt()).isNotNull();
    }

    @Test
    void publishPendingEvents_kafkaSendThrows_setsStatusFailed() {
        OutboxEvent event = OutboxEvent.builder()
                .id("evt-2")
                .topic("transaction.completed")
                .aggregateId("tx-2")
                .payload("{}")
                .status(OutboxStatus.PENDING)
                .build();

        when(outboxEventRepository.findTop100ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING))
                .thenReturn(List.of(event));
        when(kafkaTemplate.send(any(), any(), any()))
                .thenThrow(new RuntimeException("broker unavailable"));

        outboxEventPublisher.publishPendingEvents();

        assertThat(event.getStatus()).isEqualTo(OutboxStatus.FAILED);
        assertThat(event.getPublishedAt()).isNull();
    }

    @Test
    @SuppressWarnings("unchecked")
    void publishPendingEvents_failedFuture_setsStatusFailed() {
        OutboxEvent event = OutboxEvent.builder()
                .id("evt-3")
                .topic("transaction.completed")
                .aggregateId("tx-3")
                .payload("{}")
                .status(OutboxStatus.PENDING)
                .build();

        CompletableFuture<Object> failedFuture = new CompletableFuture<>();
        failedFuture.completeExceptionally(new RuntimeException("send timeout"));

        when(outboxEventRepository.findTop100ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING))
                .thenReturn(List.of(event));
        when(kafkaTemplate.send(any(), any(), any()))
                .thenReturn((CompletableFuture) failedFuture);

        outboxEventPublisher.publishPendingEvents();

        assertThat(event.getStatus()).isEqualTo(OutboxStatus.FAILED);
    }

    @Test
    void publishPendingEvents_noPendingEvents_doesNotCallKafka() {
        when(outboxEventRepository.findTop100ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING))
                .thenReturn(Collections.emptyList());

        outboxEventPublisher.publishPendingEvents();

        verify(kafkaTemplate, never()).send(any(), any(), any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void publishPendingEvents_multipleEvents_allProcessed() {
        OutboxEvent event1 = OutboxEvent.builder()
                .id("evt-a")
                .topic("transaction.completed")
                .aggregateId("tx-a")
                .payload("{}")
                .status(OutboxStatus.PENDING)
                .build();
        OutboxEvent event2 = OutboxEvent.builder()
                .id("evt-b")
                .topic("transaction.completed")
                .aggregateId("tx-b")
                .payload("{}")
                .status(OutboxStatus.PENDING)
                .build();

        when(outboxEventRepository.findTop100ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING))
                .thenReturn(List.of(event1, event2));
        when(kafkaTemplate.send(any(), any(), any()))
                .thenReturn(CompletableFuture.completedFuture(null));

        outboxEventPublisher.publishPendingEvents();

        assertThat(event1.getStatus()).isEqualTo(OutboxStatus.PUBLISHED);
        assertThat(event2.getStatus()).isEqualTo(OutboxStatus.PUBLISHED);
        assertThat(event1.getPublishedAt()).isNotNull();
        assertThat(event2.getPublishedAt()).isNotNull();
    }
}
