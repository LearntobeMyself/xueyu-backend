package org.example.xueyu.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class KafkaConsumerServiceTest {

    @Mock
    private NotificationService notificationService;

    @Mock
    private AiResultService aiResultService;

    @Mock
    private Acknowledgment acknowledgment;

    private KafkaConsumerService consumer;

    @BeforeEach
    void setUp() {
        consumer = new KafkaConsumerService();
        ReflectionTestUtils.setField(consumer, "objectMapper", new ObjectMapper());
        ReflectionTestUtils.setField(consumer, "notificationService", notificationService);
        ReflectionTestUtils.setField(consumer, "aiResultService", aiResultService);
    }

    @Test
    void highRiskIsAcknowledgedOnlyAfterTheNotificationIsStored() {
        consumer.consumeNoShowScoreResult(record("高"), acknowledgment);

        InOrder order = inOrder(notificationService, acknowledgment);
        order.verify(notificationService).create(eq("2024091204005"), eq("RESERVE_RISK"), any(), any(), eq(8L),
                eq("RESERVE_RISK:8:2024091204005"));
        order.verify(acknowledgment).acknowledge();
    }

    @Test
    void persistenceFailureIsNotAcknowledged() {
        doThrow(new IllegalStateException("db down")).when(notificationService)
                .create(any(), any(), any(), any(), anyLong(), any());

        assertThrows(IllegalStateException.class,
                () -> consumer.consumeNoShowScoreResult(record("高"), acknowledgment));

        verify(acknowledgment, never()).acknowledge();
    }

    @Test
    void lowRiskIsAcknowledgedWithoutCreatingANotification() {
        consumer.consumeNoShowScoreResult(record("低"), acknowledgment);

        verify(notificationService, never()).create(any(), any(), any(), any(), any(), any());
        verify(acknowledgment).acknowledge();
    }

    @Test
    void aiResultIsAcknowledgedAfterTransactionalPersistence() {
        ConsumerRecord<String, String> record = new ConsumerRecord<>(
                "seat-recommend-result", 0, 0L, "request-1",
                "{\"requestId\":\"request-1\",\"userId\":2024091204005,\"recommendations\":[]}");

        consumer.consumeSeatRecommendResult(record, acknowledgment);

        InOrder order = inOrder(aiResultService, acknowledgment);
        order.verify(aiResultService).acceptSeatResult(eq("request-1"), any());
        order.verify(acknowledgment).acknowledge();
    }

    @Test
    void transientAiPersistenceFailureIsNotAcknowledged() {
        ConsumerRecord<String, String> record = new ConsumerRecord<>(
                "todo-suggestion-result", 0, 0L, "request-2",
                "{\"requestId\":\"request-2\",\"userId\":2024091204005,\"suggestion\":\"ok\",\"timestamp\":1}");
        doThrow(new IllegalStateException("db down")).when(aiResultService)
                .acceptTodoResult(eq("request-2"), any());

        assertThrows(IllegalStateException.class,
                () -> consumer.consumeTodoSuggestionResult(record, acknowledgment));

        verify(acknowledgment, never()).acknowledge();
    }

    @Test
    void invalidAiContractIsAcknowledgedAsPoisonMessage() {
        ConsumerRecord<String, String> record = new ConsumerRecord<>(
                "ai-assistant-result", 0, 0L, "request-3",
                "{\"requestId\":\"request-3\",\"userId\":2024091204005,\"answer\":\"ok\",\"timestamp\":1}");
        doThrow(new AiResultContractException("bad contract")).when(aiResultService)
                .acceptAssistantResult(eq("request-3"), any());

        consumer.consumeAssistantResult(record, acknowledgment);

        verify(acknowledgment).acknowledge();
    }

    private ConsumerRecord<String, String> record(String riskLevel) {
        String json = """
                {"personId":"2024091204005","riskLevel":"%s","riskScore":0.82,
                "reservationId":8,"reserveDate":"2026-09-23","startTime":"10:00"}
                """.formatted(riskLevel);
        return new ConsumerRecord<>("ml-noshow-score-result", 0, 0L, "8", json);
    }
}
