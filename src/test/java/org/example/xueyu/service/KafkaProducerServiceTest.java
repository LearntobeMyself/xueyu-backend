package org.example.xueyu.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.example.xueyu.model.dto.kafka.RecommendRequest;
import org.example.xueyu.model.dto.kafka.TodoSuggestionRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KafkaProducerServiceTest {

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    private KafkaProducerService producer;

    @BeforeEach
    void setUp() {
        producer = new KafkaProducerService();
        ReflectionTestUtils.setField(producer, "kafkaTemplate", kafkaTemplate);
        ReflectionTestUtils.setField(producer, "objectMapper", new ObjectMapper());
        SendResult<String, String> sendResult = mock(SendResult.class);
        RecordMetadata metadata = mock(RecordMetadata.class);
        when(sendResult.getRecordMetadata()).thenReturn(metadata);
        when(metadata.topic()).thenReturn("topic");
        when(kafkaTemplate.send(anyString(), anyString(), anyString()))
                .thenReturn(CompletableFuture.completedFuture(sendResult));
    }

    @Test
    void seatRequestUsesRequestIdInJsonAndKafkaKey() {
        RecommendRequest request = new RecommendRequest();
        request.setRequestId("request-1");
        request.setUserId(2024091204005L);

        producer.sendSeatRecommendRequest(request);

        assertMessage("seat-recommend-request", "request-1");
    }

    @Test
    void todoRequestUsesRequestIdInJsonAndKafkaKey() {
        TodoSuggestionRequest request = new TodoSuggestionRequest();
        request.setRequestId("request-2");
        request.setUserId(2024091204005L);
        request.setInProgressTodos(List.of());

        producer.sendTodoSuggestionRequest(request);

        assertMessage("todo-suggestion-request", "request-2");
    }

    private void assertMessage(String topic, String requestId) {
        ArgumentCaptor<String> payload = ArgumentCaptor.forClass(String.class);
        verify(kafkaTemplate).send(
                org.mockito.ArgumentMatchers.eq(topic),
                org.mockito.ArgumentMatchers.eq(requestId),
                payload.capture());
        assertTrue(payload.getValue().contains("\"requestId\":\"" + requestId + "\""));
    }
}
