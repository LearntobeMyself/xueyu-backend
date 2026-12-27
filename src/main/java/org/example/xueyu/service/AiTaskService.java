package org.example.xueyu.service;

import org.example.xueyu.model.dto.response.ai.AiTaskResponse;
import org.example.xueyu.model.entity.AiTask;

public interface AiTaskService {

    String create(String personId, String sessionId, String type, Object requestPayload);

    void markRunning(String requestId);

    void markFailed(String requestId, String errorCode);

    AiTask find(String requestId);

    boolean completeSuccess(String requestId, String personId, String type, Object resultPayload);

    AiTaskResponse getCurrentUserTask(String requestId);

    int expireTimedOutTasks();
}
