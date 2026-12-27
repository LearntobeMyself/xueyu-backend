package org.example.xueyu.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.xueyu.common.constant.AiTaskStatus;
import org.example.xueyu.common.exception.BusinessException;
import org.example.xueyu.common.result.ResultCode;
import org.example.xueyu.mapper.AiTaskMapper;
import org.example.xueyu.model.dto.response.ai.AiTaskResponse;
import org.example.xueyu.model.entity.AiTask;
import org.example.xueyu.service.AiTaskService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class AiTaskServiceImpl implements AiTaskService {

    @Autowired
    private AiTaskMapper aiTaskMapper;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${xueyu.ai.task-timeout-minutes:5}")
    private long taskTimeoutMinutes;

    @Override
    public String create(String personId, String sessionId, String type, Object requestPayload) {
        LocalDateTime now = LocalDateTime.now();
        AiTask task = new AiTask();
        task.setRequestId(UUID.randomUUID().toString());
        task.setPersonId(personId);
        task.setSessionId(sessionId);
        task.setType(type);
        task.setStatus(AiTaskStatus.PENDING);
        task.setRequestPayload(writeJson(requestPayload));
        task.setRetryCount(0);
        task.setCreatedAt(now);
        task.setExpiresAt(now.plusMinutes(taskTimeoutMinutes));
        aiTaskMapper.insert(task);
        return task.getRequestId();
    }

    @Override
    public void markRunning(String requestId) {
        aiTaskMapper.markRunning(requestId, LocalDateTime.now());
    }

    @Override
    public void markFailed(String requestId, String errorCode) {
        aiTaskMapper.markFailed(requestId, errorCode, LocalDateTime.now());
    }

    @Override
    public AiTask find(String requestId) {
        return aiTaskMapper.selectById(requestId);
    }

    @Override
    public boolean completeSuccess(String requestId, String personId, String type, Object resultPayload) {
        return aiTaskMapper.completeSuccess(
                requestId, personId, type, writeJson(resultPayload), LocalDateTime.now()) == 1;
    }

    @Override
    public AiTaskResponse getCurrentUserTask(String requestId) {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        String personId = principal instanceof String value ? value : null;
        AiTask task = aiTaskMapper.selectById(requestId);
        if (task == null || personId == null || !personId.equals(task.getPersonId())) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "AI任务不存在");
        }
        AiTaskResponse response = new AiTaskResponse();
        response.setRequestId(task.getRequestId());
        response.setType(task.getType());
        response.setStatus(task.getStatus());
        response.setErrorCode(task.getErrorCode());
        response.setCreatedAt(task.getCreatedAt());
        response.setStartedAt(task.getStartedAt());
        response.setFinishedAt(task.getFinishedAt());
        response.setExpiresAt(task.getExpiresAt());
        if (task.getResultPayload() != null && !task.getResultPayload().isBlank()) {
            try {
                response.setResult(objectMapper.readTree(task.getResultPayload()));
            } catch (JsonProcessingException ex) {
                throw new IllegalStateException("AI任务结果格式无效", ex);
            }
        }
        return response;
    }

    @Override
    @Scheduled(fixedDelayString = "${xueyu.ai.task-timeout-scan-ms:60000}")
    public int expireTimedOutTasks() {
        return aiTaskMapper.expireTimedOut(LocalDateTime.now());
    }

    private String writeJson(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("AI任务内容无法序列化", ex);
        }
    }
}
