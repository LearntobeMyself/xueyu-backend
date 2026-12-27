package org.example.xueyu.service;

import org.example.xueyu.model.dto.kafka.AssistantResultMessage;
import org.example.xueyu.model.dto.kafka.RecommendResult;
import org.example.xueyu.model.dto.kafka.TodoSuggestionResult;

public interface AiResultService {

    void acceptSeatResult(String recordKey, RecommendResult result);

    void acceptTodoResult(String recordKey, TodoSuggestionResult result);

    void acceptAssistantResult(String recordKey, AssistantResultMessage result);
}
