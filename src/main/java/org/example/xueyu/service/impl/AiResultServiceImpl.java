package org.example.xueyu.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.xueyu.common.constant.AiTaskStatus;
import org.example.xueyu.common.constant.AiTaskType;
import org.example.xueyu.mapper.MlAiAssistantResultMapper;
import org.example.xueyu.mapper.MlSeatRecommendResultMapper;
import org.example.xueyu.mapper.MlTodoSuggestionResultMapper;
import org.example.xueyu.model.dto.kafka.AssistantResultMessage;
import org.example.xueyu.model.dto.kafka.RecommendResult;
import org.example.xueyu.model.dto.kafka.TodoSuggestionResult;
import org.example.xueyu.model.entity.AiTask;
import org.example.xueyu.model.entity.MlAiAssistantResult;
import org.example.xueyu.model.entity.MlSeatRecommendResult;
import org.example.xueyu.model.entity.MlTodoSuggestionResult;
import org.example.xueyu.service.AgentActionService;
import org.example.xueyu.service.AiResultContractException;
import org.example.xueyu.service.AiResultService;
import org.example.xueyu.service.AiTaskService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AiResultServiceImpl implements AiResultService {

    @Autowired
    private AiTaskService aiTaskService;

    @Autowired
    private MlSeatRecommendResultMapper seatRecommendResultMapper;

    @Autowired
    private MlTodoSuggestionResultMapper todoSuggestionResultMapper;

    @Autowired
    private MlAiAssistantResultMapper aiAssistantResultMapper;

    @Autowired
    private AgentActionService agentActionService;

    @Autowired
    private ObjectMapper objectMapper;

    @Override
    @Transactional(rollbackFor = Exception.class, noRollbackFor = AiResultContractException.class)
    public void acceptSeatResult(String recordKey, RecommendResult result) {
        if (!prepareTask(recordKey, result.getRequestId(), result.getUserId(), AiTaskType.SEAT_RECOMMEND, result)) {
            return;
        }
        MlSeatRecommendResult entity = new MlSeatRecommendResult();
        entity.setPersonId(String.valueOf(result.getUserId()));
        entity.setRecommendations(writeJson(result.getRecommendations()));
        entity.setCalculateTime(result.getCalculateTime());
        entity.setCalculateDuration(result.getCalculateDuration());
        seatRecommendResultMapper.insert(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class, noRollbackFor = AiResultContractException.class)
    public void acceptTodoResult(String recordKey, TodoSuggestionResult result) {
        if (!prepareTask(recordKey, result.getRequestId(), result.getUserId(), AiTaskType.TODO_SUGGESTION, result)) {
            return;
        }
        MlTodoSuggestionResult entity = new MlTodoSuggestionResult();
        entity.setPersonId(String.valueOf(result.getUserId()));
        entity.setSuggestion(result.getSuggestion());
        entity.setTimestamp(result.getTimestamp());
        todoSuggestionResultMapper.insert(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class, noRollbackFor = AiResultContractException.class)
    public void acceptAssistantResult(String recordKey, AssistantResultMessage result) {
        if (!prepareTask(recordKey, result.getRequestId(), result.getUserId(), AiTaskType.AI_ASSISTANT, result)) {
            return;
        }
        MlAiAssistantResult entity = new MlAiAssistantResult();
        entity.setRequestId(result.getRequestId());
        entity.setPersonId(String.valueOf(result.getUserId()));
        entity.setAnswer(result.getAnswer());
        entity.setTimestamp(result.getTimestamp());
        try {
            aiAssistantResultMapper.insert(entity);
        } catch (DuplicateKeyException ignored) {
            // 兼容升级前没有 ai_task 的助理请求；旧结果表本身已有 request_id 唯一键。
        }
        if (result.getPendingIntent() != null) {
            AiTask task = aiTaskService.find(result.getRequestId());
            agentActionService.createFromIntent(
                    result.getRequestId(),
                    String.valueOf(result.getUserId()),
                    task == null ? null : task.getSessionId(),
                    result.getPendingIntent());
        }
    }

    private boolean prepareTask(String recordKey, String requestId, Long userId,
                                String expectedType, Object resultPayload) {
        String normalizedRequestId = normalize(requestId);
        if (normalizedRequestId == null) {
            return true;
        }
        if (!normalizedRequestId.equals(recordKey)) {
            failContract(normalizedRequestId, "RESULT_KEY_MISMATCH", "结果JSON requestId与Kafka key不一致");
        }
        AiTask task = aiTaskService.find(normalizedRequestId);
        if (task == null) {
            return true;
        }
        String personId = userId == null ? null : String.valueOf(userId);
        if (!expectedType.equals(task.getType())) {
            failContract(normalizedRequestId, "RESULT_TYPE_MISMATCH", "AI结果类型与任务不一致");
        }
        if (personId == null || !personId.equals(task.getPersonId())) {
            failContract(normalizedRequestId, "RESULT_PERSON_MISMATCH", "AI结果用户与任务所属用户不一致");
        }
        if (AiTaskStatus.SUCCESS.equals(task.getStatus())) {
            return false;
        }
        if (AiTaskStatus.FAILED.equals(task.getStatus())
                || AiTaskStatus.TIMEOUT.equals(task.getStatus())
                || AiTaskStatus.CANCELLED.equals(task.getStatus())) {
            return false;
        }
        return aiTaskService.completeSuccess(
                normalizedRequestId, personId, expectedType, resultPayload);
    }

    private void failContract(String requestId, String errorCode, String message) {
        aiTaskService.markFailed(requestId, errorCode);
        throw new AiResultContractException(message);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("AI结果无法序列化", ex);
        }
    }
}
