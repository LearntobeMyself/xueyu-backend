package org.example.xueyu.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.xueyu.common.constant.AiTaskStatus;
import org.example.xueyu.common.constant.AiTaskType;
import org.example.xueyu.common.exception.BusinessException;
import org.example.xueyu.mapper.AiTaskMapper;
import org.example.xueyu.model.entity.AiTask;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiTaskServiceImplTest {

    @Mock
    private AiTaskMapper aiTaskMapper;

    private AiTaskServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AiTaskServiceImpl();
        ReflectionTestUtils.setField(service, "aiTaskMapper", aiTaskMapper);
        ReflectionTestUtils.setField(service, "objectMapper", new ObjectMapper());
        ReflectionTestUtils.setField(service, "taskTimeoutMinutes", 5L);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createPersistsPendingTaskBeforeReturningRequestId() {
        ArgumentCaptor<AiTask> captor = ArgumentCaptor.forClass(AiTask.class);

        String requestId = service.create(
                "2024091204005", null, AiTaskType.SEAT_RECOMMEND, Map.of("roomId", 1));

        verify(aiTaskMapper).insert(captor.capture());
        AiTask task = captor.getValue();
        assertEquals(requestId, task.getRequestId());
        assertEquals(AiTaskStatus.PENDING, task.getStatus());
        assertEquals("2024091204005", task.getPersonId());
        assertNotNull(task.getExpiresAt());
    }

    @Test
    void callbacksUseConditionalStateUpdates() {
        service.markRunning("request-1");
        service.markFailed("request-2", "KAFKA_SEND_FAILED");

        verify(aiTaskMapper).markRunning(eq("request-1"), any());
        verify(aiTaskMapper).markFailed(eq("request-2"), eq("KAFKA_SEND_FAILED"), any());
    }

    @Test
    void taskCannotBeReadByAnotherUser() {
        AiTask task = new AiTask();
        task.setRequestId("request-1");
        task.setPersonId("2024091204005");
        when(aiTaskMapper.selectById("request-1")).thenReturn(task);
        login("2024091204006");

        BusinessException exception = assertThrows(
                BusinessException.class, () -> service.getCurrentUserTask("request-1"));

        assertEquals(404, exception.getCode());
    }

    @Test
    void timeoutScanDelegatesToConditionalUpdate() {
        when(aiTaskMapper.expireTimedOut(any())).thenReturn(3);

        assertEquals(3, service.expireTimedOutTasks());
    }

    private void login(String personId) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(personId, null));
    }
}
