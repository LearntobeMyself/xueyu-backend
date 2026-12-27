package org.example.xueyu.service.impl;

import org.example.xueyu.model.dto.request.ai.AssistantRequest;
import org.example.xueyu.model.dto.response.ai.AssistantResponse;
import org.example.xueyu.model.dto.response.ai.RecommendResponse;
import org.example.xueyu.service.AIService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AIServiceImpl implements AIService {
    @Override
    public List<RecommendResponse> getSeatRecommendations(String reserveDate, String reserveTime, Integer roomId, Integer recommendCount) {
        return List.of();
    }

    @Override
    public AssistantResponse getAssistantResponse(AssistantRequest request) {
        return null;
    }
}
