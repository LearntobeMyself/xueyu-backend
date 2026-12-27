package org.example.xueyu.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.xueyu.common.constant.AgentActionStatus;
import org.example.xueyu.common.constant.AgentActionType;
import org.example.xueyu.common.exception.BusinessException;
import org.example.xueyu.mapper.AdminAuditLogMapper;
import org.example.xueyu.mapper.AgentActionMapper;
import org.example.xueyu.mapper.UserMapper;
import org.example.xueyu.model.dto.kafka.AgentActionIntent;
import org.example.xueyu.model.dto.request.todo.TodoCreateRequest;
import org.example.xueyu.model.dto.request.todo.TodoStatusRequest;
import org.example.xueyu.model.dto.response.ai.AgentActionResponse;
import org.example.xueyu.model.dto.response.todo.TodoCreateResponse;
import org.example.xueyu.model.entity.AdminAuditLog;
import org.example.xueyu.model.entity.AgentAction;
import org.example.xueyu.model.entity.User;
import org.example.xueyu.service.TodoService;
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

import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AgentActionServiceImplTest {

    @Mock
    private AgentActionMapper agentActionMapper;
    @Mock
    private AdminAuditLogMapper adminAuditLogMapper;
    @Mock
    private UserMapper userMapper;
    @Mock
    private TodoService todoService;

    private AgentActionServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AgentActionServiceImpl();
        ReflectionTestUtils.setField(service, "agentActionMapper", agentActionMapper);
        ReflectionTestUtils.setField(service, "adminAuditLogMapper", adminAuditLogMapper);
        ReflectionTestUtils.setField(service, "userMapper", userMapper);
        ReflectionTestUtils.setField(service, "todoService", todoService);
        ReflectionTestUtils.setField(service, "objectMapper", new ObjectMapper());
        ReflectionTestUtils.setField(service, "actionTtlSeconds", 300L);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createFromIntentPersistsPendingDraftWithoutExecuting() {
        AgentActionIntent intent = intent("CREATE_TODO", Map.of("title", "复习"), "创建待办");

        AgentActionResponse response = service.createFromIntent(
                "request-1", "2024091204005", "session-1", intent);

        ArgumentCaptor<AgentAction> captor = ArgumentCaptor.forClass(AgentAction.class);
        verify(agentActionMapper).insert(captor.capture());
        verify(todoService, never()).createTodo(any());
        AgentAction saved = captor.getValue();
        assertEquals(response.getActionId(), saved.getActionId());
        assertEquals(AgentActionStatus.PENDING, saved.getStatus());
        assertEquals(AgentActionType.CREATE_TODO, saved.getType());
        assertEquals("2024091204005", saved.getPersonId());
        assertNotNull(saved.getExpiresAt());
    }

    @Test
    void anotherUserCannotReadDraft() {
        when(agentActionMapper.selectById("action-1")).thenReturn(pendingAction());
        login("2024091204006");

        BusinessException exception = assertThrows(
                BusinessException.class, () -> service.getCurrentUserAction("action-1"));

        assertEquals(404, exception.getCode());
        verify(todoService, never()).createTodo(any());
    }

    @Test
    void expiredDraftCannotBeReadOrExecuted() {
        AgentAction action = pendingAction();
        action.setExpiresAt(LocalDateTime.now().minusMinutes(1));
        when(agentActionMapper.selectById("action-1")).thenReturn(action);
        login("2024091204005");

        BusinessException exception = assertThrows(
                BusinessException.class, () -> service.getCurrentUserAction("action-1"));

        assertEquals(409, exception.getCode());
        verify(todoService, never()).createTodo(any());
        verify(todoService, never()).deleteTodo(any());
    }

    @Test
    void unconfirmedDraftDoesNotExecuteBusinessService() {
        service.createFromIntent("request-1", "2024091204005", null,
                intent("DELETE_TODO", Map.of("todo_id", 9), "删除待办"));

        verify(todoService, never()).deleteTodo(any());
        verify(todoService, never()).createTodo(any(TodoCreateRequest.class));
        verify(todoService, never()).updateTodoStatus(any(), any());
        verify(adminAuditLogMapper, never()).insert(any(AdminAuditLog.class));
    }

    @Test
    void confirmExecutesTodoServiceOnceAndWritesAudit() {
        AgentAction action = pendingAction();
        when(agentActionMapper.selectByIdForUpdate("action-1")).thenReturn(action);
        when(todoService.createTodo(any(TodoCreateRequest.class))).thenReturn(new TodoCreateResponse());
        User user = new User();
        user.setRealName("张三");
        when(userMapper.selectByPersonId("2024091204005")).thenReturn(user);
        login("2024091204005");

        AgentActionResponse first = service.confirm("action-1");
        action.setStatus(AgentActionStatus.CONFIRMED);
        AgentActionResponse second = service.confirm("action-1");

        verify(todoService).createTodo(any(TodoCreateRequest.class));
        verify(adminAuditLogMapper).insert(any(AdminAuditLog.class));
        assertEquals(AgentActionStatus.CONFIRMED, first.getStatus());
        assertEquals(first.getActionId(), second.getActionId());
    }

    @Test
    void anotherUserCannotConfirm() {
        when(agentActionMapper.selectByIdForUpdate("action-1")).thenReturn(pendingAction());
        login("2024091204006");

        BusinessException exception = assertThrows(
                BusinessException.class, () -> service.confirm("action-1"));

        assertEquals(404, exception.getCode());
        verify(todoService, never()).createTodo(any());
    }

    @Test
    void cancelDoesNotExecuteAndRejectsLaterConfirm() {
        AgentAction action = pendingAction();
        when(agentActionMapper.selectByIdForUpdate("action-1")).thenReturn(action);
        login("2024091204005");

        assertEquals(AgentActionStatus.CANCELLED, service.cancel("action-1").getStatus());
        verify(todoService, never()).createTodo(any());

        action.setStatus(AgentActionStatus.CANCELLED);
        BusinessException exception = assertThrows(
                BusinessException.class, () -> service.confirm("action-1"));
        assertEquals(409, exception.getCode());
    }

    @Test
    void completeTodoIsExecutedOnlyAfterConfirm() {
        AgentAction action = pendingAction();
        action.setType(AgentActionType.COMPLETE_TODO);
        action.setPayload("{\"todo_id\":12}");
        when(agentActionMapper.selectByIdForUpdate("action-1")).thenReturn(action);
        login("2024091204005");
        when(userMapper.selectByPersonId("2024091204005")).thenReturn(new User());

        service.confirm("action-1");

        verify(todoService).updateTodoStatus(org.mockito.ArgumentMatchers.eq(12), any(TodoStatusRequest.class));
    }

    @Test
    void pendingLookupForOtherUserReturnsNull() {
        when(agentActionMapper.selectByRequestId("request-1")).thenReturn(pendingAction());

        assertNull(service.findPendingForRequest("request-1", "2024091204006"));
    }

    private AgentAction pendingAction() {
        AgentAction action = new AgentAction();
        action.setActionId("action-1");
        action.setRequestId("request-1");
        action.setPersonId("2024091204005");
        action.setType(AgentActionType.CREATE_TODO);
        action.setStatus(AgentActionStatus.PENDING);
        action.setPayload("{\"title\":\"复习\"}");
        action.setSummary("创建待办");
        action.setExpiresAt(LocalDateTime.now().plusMinutes(5));
        action.setCreatedAt(LocalDateTime.now());
        return action;
    }

    private AgentActionIntent intent(String type, Map<String, Object> payload, String summary) {
        AgentActionIntent intent = new AgentActionIntent();
        intent.setType(type);
        intent.setPayload(payload);
        intent.setSummary(summary);
        return intent;
    }

    private void login(String personId) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(personId, null));
    }
}
