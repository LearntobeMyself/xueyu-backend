package org.example.xueyu.service;

import org.example.xueyu.model.dto.kafka.AgentActionIntent;
import org.example.xueyu.model.dto.response.ai.AgentActionResponse;
import org.example.xueyu.model.dto.response.ai.PendingActionResponse;

public interface AgentActionService {

    AgentActionResponse createFromIntent(String requestId, String personId, String sessionId,
                                         AgentActionIntent intent);

    AgentActionResponse getCurrentUserAction(String actionId);

    PendingActionResponse findPendingForRequest(String requestId, String personId);

    AgentActionResponse confirm(String actionId);

    AgentActionResponse cancel(String actionId);
}
