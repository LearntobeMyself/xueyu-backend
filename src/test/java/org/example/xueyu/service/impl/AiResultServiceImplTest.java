package org.example.xueyu.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.xueyu.common.constant.AiTaskStatus;
import org.example.xueyu.common.constant.AiTaskType;
import org.example.xueyu.mapper.MlAiAssistantResultMapper;
import org.example.xueyu.mapper.MlSeatRecommendResultMapper;
import org.example.xueyu.mapper.MlTodoSuggestionResultMapper;
import org.example.xueyu.model.dto.kafka.AgentActionIntent;
import org.example.xueyu.model.dto.kafka.AssistantResultMessage;
import org.example.xueyu.model.dto.kafka.RecommendResult;
import org.example.xueyu.model.entity.AiTask;
import org.example.xueyu.model.entity.MlAiAssistantResult;
import org.example.xueyu.model.entity.MlSeatRecommendResult;
import org.example.xueyu.service.AgentActionService;
import org.example.xueyu.service.AiResultContractException;
import org.example.xueyu.service.AiTaskService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiResultServiceImplTest {

    @Mock
    private AiTaskService aiTaskService;
    @Mock
    private MlSeatRecommendResultMapper seatMapper;
    @Mock
    private MlTodoSuggestionResultMapper todoMapper;
    @Mock
    private MlAiAssistantResultMapper assistantMapper;
    @Mock
    private AgentActionService agentActionService;

    private AiResultServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AiResultServiceImpl();
        ReflectionTestUtils.setField(service, "aiTaskService", aiTaskService);
        ReflectionTestUtils.setField(service, "seatRecommendResultMapper", seatMapper);
        ReflectionTestUtils.setField(service, "todoSuggestionResultMapper", todoMapper);
        ReflectionTestUtils.setField(service, "aiAssistantResultMapper", assistantMapper);
        ReflectionTestUtils.setField(service, "agentActionService", agentActionService);
        ReflectionTestUtils.setField(service, "objectMapper", new ObjectMapper());
    }

    @Test
    void validResultCompletesTaskAndWritesLegacyResultOnce() {
        RecommendResult result = seatResult();
        when(aiTaskService.find("request-1")).thenReturn(task(AiTaskStatus.RUNNING, AiTaskType.SEAT_RECOMMEND));
        when(aiTaskService.completeSuccess(
                eq("request-1"), eq("2024091204005"), eq(AiTaskType.SEAT_RECOMMEND), any()))
                .thenReturn(true);

        service.acceptSeatResult("request-1", result);

        verify(seatMapper).insert(any(MlSeatRecommendResult.class));
    }

    @Test
    void duplicateSuccessDoesNotWriteAnotherLegacyRow() {
        when(aiTaskService.find("request-1")).thenReturn(task(AiTaskStatus.SUCCESS, AiTaskType.SEAT_RECOMMEND));

        service.acceptSeatResult("request-1", seatResult());

        verify(aiTaskService, never()).completeSuccess(any(), any(), any(), any());
        verify(seatMapper, never()).insert(any(MlSeatRecommendResult.class));
    }

    @Test
    void personMismatchFailsTheTaskAndRejectsTheResult() {
        RecommendResult result = seatResult();
        result.setUserId(2024091204006L);
        when(aiTaskService.find("request-1")).thenReturn(task(AiTaskStatus.RUNNING, AiTaskType.SEAT_RECOMMEND));

        assertThrows(AiResultContractException.class,
                () -> service.acceptSeatResult("request-1", result));

        verify(aiTaskService).markFailed("request-1", "RESULT_PERSON_MISMATCH");
        verify(seatMapper, never()).insert(any(MlSeatRecommendResult.class));
    }

    @Test
    void keyMismatchRejectsTheResult() {
        assertThrows(AiResultContractException.class,
                () -> service.acceptSeatResult("other-key", seatResult()));

        verify(aiTaskService).markFailed("request-1", "RESULT_KEY_MISMATCH");
    }

    @Test
    void oldMessageWithoutRequestIdStillUsesLegacyStorage() {
        RecommendResult result = seatResult();
        result.setRequestId(null);

        service.acceptSeatResult("2024091204005", result);

        verify(seatMapper).insert(any(MlSeatRecommendResult.class));
        verify(aiTaskService, never()).find(any());
    }

    @Test
    void assistantResultUsesTheSameTaskOwnershipRule() {
        AssistantResultMessage result = new AssistantResultMessage();
        result.setRequestId("request-1");
        result.setUserId(2024091204005L);
        result.setAnswer("answer");
        when(aiTaskService.find("request-1")).thenReturn(task(AiTaskStatus.RUNNING, AiTaskType.AI_ASSISTANT));
        when(aiTaskService.completeSuccess(
                eq("request-1"), eq("2024091204005"), eq(AiTaskType.AI_ASSISTANT), any()))
                .thenReturn(true);

        service.acceptAssistantResult("request-1", result);

        verify(assistantMapper).insert(any(MlAiAssistantResult.class));
    }

    @Test
    void assistantIntentCreatesDraftWithoutExecutingTodo() {
        AssistantResultMessage result = assistantResult();
        AgentActionIntent intent = new AgentActionIntent();
        intent.setType("DELETE_TODO");
        intent.setPayload(java.util.Map.of("todo_id", 8));
        intent.setSummary("删除待办");
        result.setPendingIntent(intent);
        AiTask running = task(AiTaskStatus.RUNNING, AiTaskType.AI_ASSISTANT);
        running.setSessionId("session-9");
        when(aiTaskService.find("request-1")).thenReturn(running);
        when(aiTaskService.completeSuccess(
                eq("request-1"), eq("2024091204005"), eq(AiTaskType.AI_ASSISTANT), any()))
                .thenReturn(true);

        service.acceptAssistantResult("request-1", result);

        verify(assistantMapper).insert(any(MlAiAssistantResult.class));
        verify(agentActionService).createFromIntent(
                eq("request-1"), eq("2024091204005"), eq("session-9"), eq(intent));
    }

    @Test
    void duplicateAssistantSuccessDoesNotCreateAnotherDraft() {
        when(aiTaskService.find("request-1")).thenReturn(task(AiTaskStatus.SUCCESS, AiTaskType.AI_ASSISTANT));

        AssistantResultMessage result = assistantResult();
        AgentActionIntent intent = new AgentActionIntent();
        intent.setType("CREATE_TODO");
        intent.setPayload(java.util.Map.of("title", "复习"));
        result.setPendingIntent(intent);

        service.acceptAssistantResult("request-1", result);

        verify(assistantMapper, never()).insert(any(MlAiAssistantResult.class));
        verify(agentActionService, never()).createFromIntent(any(), any(), any(), any());
    }

    private AssistantResultMessage assistantResult() {
        AssistantResultMessage result = new AssistantResultMessage();
        result.setRequestId("request-1");
        result.setUserId(2024091204005L);
        result.setAnswer("answer");
        return result;
    }

    private RecommendResult seatResult() {
        RecommendResult result = new RecommendResult();
        result.setRequestId("request-1");
        result.setUserId(2024091204005L);
        result.setRecommendations(List.of());
        return result;
    }

    private AiTask task(String status, String type) {
        AiTask task = new AiTask();
        task.setRequestId("request-1");
        task.setPersonId("2024091204005");
        task.setType(type);
        task.setStatus(status);
        return task;
    }
}
