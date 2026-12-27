package org.example.xueyu.controller;

import org.example.xueyu.common.constant.AiTaskType;
import org.example.xueyu.model.dto.kafka.RecommendRequest;
import org.example.xueyu.model.dto.kafka.TodoSuggestionRequest;
import org.example.xueyu.model.dto.request.ai.AssistantRequest;
import org.example.xueyu.model.entity.Todo;
import org.example.xueyu.service.AiTaskService;
import org.example.xueyu.service.KafkaProducerService;
import org.example.xueyu.service.TodoService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.support.SendResult;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiTaskSubmissionTest {

    @Mock
    private AiTaskService aiTaskService;
    @Mock
    private KafkaProducerService kafkaProducerService;
    @Mock
    private TodoService todoService;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("2024091204005", null));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void seatTaskIsStoredBeforeKafkaSendAndReturnsRequestId() {
        AIController controller = new AIController();
        ReflectionTestUtils.setField(controller, "aiTaskService", aiTaskService);
        ReflectionTestUtils.setField(controller, "kafkaProducerService", kafkaProducerService);
        when(aiTaskService.create(eq("2024091204005"), eq(null), eq(AiTaskType.SEAT_RECOMMEND), any()))
                .thenReturn("request-1");
        when(kafkaProducerService.sendSeatRecommendRequest(any()))
                .thenReturn(successfulSend());

        var response = controller.getSeatRecommendations(null, null, null, 5);

        assertEquals("request-1", response.getData());
        InOrder order = inOrder(aiTaskService, kafkaProducerService);
        order.verify(aiTaskService).create(eq("2024091204005"), eq(null), eq(AiTaskType.SEAT_RECOMMEND), any());
        order.verify(kafkaProducerService).sendSeatRecommendRequest(any(RecommendRequest.class));
        verify(aiTaskService).markRunning("request-1");
    }

    @Test
    void todoTaskReturnsRequestId() {
        TodoController controller = new TodoController();
        ReflectionTestUtils.setField(controller, "todoService", todoService);
        ReflectionTestUtils.setField(controller, "aiTaskService", aiTaskService);
        ReflectionTestUtils.setField(controller, "kafkaProducerService", kafkaProducerService);
        when(todoService.getInProgressTodos("2024091204005")).thenReturn(List.of(new Todo()));
        when(aiTaskService.create(eq("2024091204005"), eq(null), eq(AiTaskType.TODO_SUGGESTION), any()))
                .thenReturn("request-2");
        when(kafkaProducerService.sendTodoSuggestionRequest(any()))
                .thenReturn(successfulSend());

        var response = controller.getTodoSuggestion();

        assertEquals("request-2", response.getData());
        verify(kafkaProducerService).sendTodoSuggestionRequest(any(TodoSuggestionRequest.class));
        verify(aiTaskService).markRunning("request-2");
    }

    @Test
    void assistantKeepsReturningRequestId() {
        AIController controller = new AIController();
        ReflectionTestUtils.setField(controller, "aiTaskService", aiTaskService);
        ReflectionTestUtils.setField(controller, "kafkaProducerService", kafkaProducerService);
        AssistantRequest request = new AssistantRequest();
        request.setQuestion("如何复习");
        when(aiTaskService.create(eq("2024091204005"), eq(null), eq(AiTaskType.AI_ASSISTANT), any()))
                .thenReturn("request-3");
        when(kafkaProducerService.sendAssistantRequest(any())).thenReturn(successfulSend());

        assertEquals("request-3", controller.getAssistantResponse(request).getData());
    }

    @Test
    void assistantForwardsOptionalSessionId() {
        AIController controller = new AIController();
        ReflectionTestUtils.setField(controller, "aiTaskService", aiTaskService);
        ReflectionTestUtils.setField(controller, "kafkaProducerService", kafkaProducerService);
        AssistantRequest request = new AssistantRequest();
        request.setQuestion("如何复习");
        request.setSessionId("session-9");
        when(aiTaskService.create(eq("2024091204005"), eq("session-9"), eq(AiTaskType.AI_ASSISTANT), any()))
                .thenReturn("request-4");
        when(kafkaProducerService.sendAssistantRequest(any())).thenReturn(successfulSend());

        assertEquals("request-4", controller.getAssistantResponse(request).getData());
    }

    @SuppressWarnings("unchecked")
    private CompletableFuture<SendResult<String, String>> successfulSend() {
        return CompletableFuture.completedFuture(mock(SendResult.class));
    }
}
