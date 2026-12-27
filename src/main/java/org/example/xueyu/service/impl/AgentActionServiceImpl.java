package org.example.xueyu.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.xueyu.common.constant.AgentActionStatus;
import org.example.xueyu.common.constant.AgentActionType;
import org.example.xueyu.common.exception.BusinessException;
import org.example.xueyu.common.result.ResultCode;
import org.example.xueyu.mapper.AdminAuditLogMapper;
import org.example.xueyu.mapper.AgentActionMapper;
import org.example.xueyu.mapper.UserMapper;
import org.example.xueyu.model.dto.kafka.AgentActionIntent;
import org.example.xueyu.model.dto.request.todo.TodoCreateRequest;
import org.example.xueyu.model.dto.request.todo.TodoScheduleChange;
import org.example.xueyu.model.dto.request.todo.TodoStatusRequest;
import org.example.xueyu.model.dto.response.ai.AgentActionResponse;
import org.example.xueyu.model.dto.response.ai.PendingActionResponse;
import org.example.xueyu.model.entity.AdminAuditLog;
import org.example.xueyu.model.entity.AgentAction;
import org.example.xueyu.model.entity.User;
import org.example.xueyu.service.AgentActionService;
import org.example.xueyu.service.TodoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class AgentActionServiceImpl implements AgentActionService {

    @Autowired
    private AgentActionMapper agentActionMapper;

    @Autowired
    private AdminAuditLogMapper adminAuditLogMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private TodoService todoService;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${xueyu.ai.action-ttl-seconds:300}")
    private long actionTtlSeconds;

    @Override
    public AgentActionResponse createFromIntent(String requestId, String personId, String sessionId,
                                                AgentActionIntent intent) {
        if (requestId == null || requestId.isBlank() || personId == null || personId.isBlank() || intent == null) {
            return null;
        }
        String type = AgentActionType.normalize(intent.getType());
        if (type == null || intent.getPayload() == null || intent.getPayload().isEmpty()) {
            return null;
        }
        String summary = intent.getSummary() == null || intent.getSummary().isBlank()
                ? type : intent.getSummary().trim();
        LocalDateTime now = LocalDateTime.now();
        AgentAction action = new AgentAction();
        action.setActionId(UUID.randomUUID().toString());
        action.setRequestId(requestId.trim());
        action.setPersonId(personId);
        action.setSessionId(blankToNull(sessionId));
        action.setType(type);
        action.setStatus(AgentActionStatus.PENDING);
        action.setPayload(writeJson(intent.getPayload()));
        action.setSummary(summary.length() > 500 ? summary.substring(0, 500) : summary);
        action.setCreatedAt(now);
        action.setExpiresAt(now.plusSeconds(actionTtlSeconds));
        try {
            agentActionMapper.insert(action);
            return toResponse(action);
        } catch (DuplicateKeyException ex) {
            AgentAction existing = agentActionMapper.selectByRequestId(requestId.trim());
            return existing == null ? null : toResponse(existing);
        }
    }

    @Override
    public AgentActionResponse getCurrentUserAction(String actionId) {
        AgentAction action = agentActionMapper.selectById(actionId);
        AgentAction owned = requireOwned(action);
        expireIfNeeded(owned);
        if (AgentActionStatus.EXPIRED.equals(owned.getStatus())) {
            throw new BusinessException(ResultCode.CONFLICT.getCode(), "操作草稿已过期");
        }
        return toResponse(owned);
    }

    @Override
    public PendingActionResponse findPendingForRequest(String requestId, String personId) {
        if (requestId == null || personId == null) {
            return null;
        }
        AgentAction action = agentActionMapper.selectByRequestId(requestId);
        if (action == null || !personId.equals(action.getPersonId())) {
            return null;
        }
        expireIfNeeded(action);
        if (!AgentActionStatus.PENDING.equals(action.getStatus())) {
            return null;
        }
        return toPending(action);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AgentActionResponse confirm(String actionId) {
        AgentAction action = requireOwned(agentActionMapper.selectByIdForUpdate(actionId));
        expireIfNeeded(action);
        if (AgentActionStatus.CONFIRMED.equals(action.getStatus())) {
            return toResponse(action);
        }
        if (!AgentActionStatus.PENDING.equals(action.getStatus())) {
            throw conflict(action.getStatus());
        }
        Object result = execute(action);
        LocalDateTime now = LocalDateTime.now();
        action.setStatus(AgentActionStatus.CONFIRMED);
        action.setResultPayload(writeJson(result));
        action.setConfirmedAt(now);
        action.setExecutedAt(now);
        agentActionMapper.updateById(action);
        writeAudit(action);
        return toResponse(action);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AgentActionResponse cancel(String actionId) {
        AgentAction action = requireOwned(agentActionMapper.selectByIdForUpdate(actionId));
        expireIfNeeded(action);
        if (AgentActionStatus.CANCELLED.equals(action.getStatus())) {
            return toResponse(action);
        }
        if (!AgentActionStatus.PENDING.equals(action.getStatus())) {
            throw conflict(action.getStatus());
        }
        action.setStatus(AgentActionStatus.CANCELLED);
        action.setCancelledAt(LocalDateTime.now());
        agentActionMapper.updateById(action);
        return toResponse(action);
    }

    private Object execute(AgentAction action) {
        JsonNode payload = readTree(action.getPayload());
        return switch (action.getType()) {
            case AgentActionType.CREATE_TODO -> todoService.createTodo(toCreateRequest(payload));
            case AgentActionType.COMPLETE_TODO -> {
                TodoStatusRequest request = new TodoStatusRequest();
                request.setStatus("DONE");
                yield todoService.updateTodoStatus(requiredTodoId(payload), request);
            }
            case AgentActionType.DELETE_TODO -> {
                Integer todoId = requiredTodoId(payload);
                todoService.deleteTodo(todoId);
                yield Map.of("todoId", todoId, "deleted", true);
            }
            case AgentActionType.BATCH_UPDATE_TODOS ->
                    Map.of("updated", todoService.applyScheduleChanges(toScheduleChanges(payload)));
            default -> throw new BusinessException(ResultCode.CONFLICT.getCode(), "不支持的操作类型");
        };
    }

    private TodoCreateRequest toCreateRequest(JsonNode payload) {
        TodoCreateRequest request = new TodoCreateRequest();
        request.setTitle(text(payload, "title"));
        if (request.getTitle() == null || request.getTitle().isBlank()) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "待办标题不能为空");
        }
        request.setDescription(text(payload, "description"));
        String dueDate = text(payload, "due_date", "dueDate");
        request.setDueDate(dueDate == null ? LocalDate.now() : LocalDate.parse(dueDate));
        String priority = text(payload, "priority");
        request.setPriority(priority == null || priority.isBlank() ? "MEDIUM" : priority);
        return request;
    }

    private List<TodoScheduleChange> toScheduleChanges(JsonNode payload) {
        JsonNode changes = payload.path("changes");
        if (!changes.isArray() || changes.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "批量更新内容为空");
        }
        List<TodoScheduleChange> result = new ArrayList<>();
        for (JsonNode node : changes) {
            TodoScheduleChange change = new TodoScheduleChange();
            change.setTodoId(intValue(node, "todo_id", "todoId"));
            change.setNewPriority(text(node, "new_priority", "newPriority", "priority"));
            change.setNewDescription(text(node, "new_description", "newDescription"));
            result.add(change);
        }
        return result;
    }

    private Integer requiredTodoId(JsonNode payload) {
        Integer todoId = intValue(payload, "todo_id", "todoId");
        if (todoId == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "待办ID不能为空");
        }
        return todoId;
    }

    private void expireIfNeeded(AgentAction action) {
        if (!AgentActionStatus.PENDING.equals(action.getStatus())) {
            return;
        }
        if (action.getExpiresAt() != null && !action.getExpiresAt().isAfter(LocalDateTime.now())) {
            action.setStatus(AgentActionStatus.EXPIRED);
            agentActionMapper.updateById(action);
        }
    }

    private AgentAction requireOwned(AgentAction action) {
        String personId = currentPersonId();
        if (action == null || personId == null || !personId.equals(action.getPersonId())) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "操作草稿不存在");
        }
        return action;
    }

    private BusinessException conflict(String status) {
        if (AgentActionStatus.EXPIRED.equals(status)) {
            return new BusinessException(ResultCode.CONFLICT.getCode(), "操作草稿已过期");
        }
        if (AgentActionStatus.CANCELLED.equals(status)) {
            return new BusinessException(ResultCode.CONFLICT.getCode(), "操作草稿已取消");
        }
        if (AgentActionStatus.CONFIRMED.equals(status)) {
            return new BusinessException(ResultCode.CONFLICT.getCode(), "操作草稿已确认");
        }
        return new BusinessException(ResultCode.CONFLICT.getCode(), "操作草稿不可用");
    }

    private void writeAudit(AgentAction action) {
        User user = userMapper.selectByPersonId(action.getPersonId());
        AdminAuditLog log = new AdminAuditLog();
        log.setOperatorPersonId(action.getPersonId());
        log.setOperatorName(user == null || user.getRealName() == null ? "" : user.getRealName());
        log.setAction("AGENT_ACTION_CONFIRM");
        log.setTargetType("AGENT_ACTION");
        log.setTargetId(action.getActionId());
        log.setDetail(action.getType() + " " + action.getSummary());
        adminAuditLogMapper.insert(log);
    }

    private AgentActionResponse toResponse(AgentAction action) {
        AgentActionResponse response = new AgentActionResponse();
        response.setActionId(action.getActionId());
        response.setRequestId(action.getRequestId());
        response.setType(action.getType());
        response.setStatus(action.getStatus());
        response.setSummary(action.getSummary());
        response.setPayload(readTree(action.getPayload()));
        response.setResult(readTree(action.getResultPayload()));
        response.setExpiresIn(expiresIn(action));
        response.setExpiresAt(action.getExpiresAt());
        response.setCreatedAt(action.getCreatedAt());
        response.setConfirmedAt(action.getConfirmedAt());
        response.setCancelledAt(action.getCancelledAt());
        response.setExecutedAt(action.getExecutedAt());
        return response;
    }

    private PendingActionResponse toPending(AgentAction action) {
        PendingActionResponse response = new PendingActionResponse();
        response.setActionId(action.getActionId());
        response.setType(action.getType());
        response.setSummary(action.getSummary());
        response.setExpiresIn(expiresIn(action));
        return response;
    }

    private Integer expiresIn(AgentAction action) {
        if (action.getExpiresAt() == null) {
            return 0;
        }
        long seconds = Duration.between(LocalDateTime.now(), action.getExpiresAt()).getSeconds();
        return (int) Math.max(0, seconds);
    }

    private String currentPersonId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return null;
        }
        Object principal = authentication.getPrincipal();
        return principal instanceof String value ? value : null;
    }

    private String writeJson(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Agent操作内容无法序列化", ex);
        }
    }

    private JsonNode readTree(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readTree(json);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Agent操作内容格式无效", ex);
        }
    }

    private String text(JsonNode node, String... fields) {
        for (String field : fields) {
            JsonNode value = node.get(field);
            if (value != null && !value.isNull() && !value.asText().isBlank()) {
                return value.asText();
            }
        }
        return null;
    }

    private Integer intValue(JsonNode node, String... fields) {
        for (String field : fields) {
            JsonNode value = node.get(field);
            if (value != null && value.canConvertToInt()) {
                return value.asInt();
            }
        }
        return null;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
