package org.example.xueyu.service;

import org.example.xueyu.common.result.ApiResult;
import org.example.xueyu.model.dto.request.ai.*;
import org.example.xueyu.model.dto.response.ai.*;

import java.util.List;

public interface AIService {

    /**
     * 6.1 个性化座位推荐
     */
    List<RecommendResponse> getSeatRecommendations(String reserveDate, String reserveTime, Integer roomId, Integer recommendCount);

    /**
     * 6.2 AI助理
     */
    AssistantResponse getAssistantResponse(AssistantRequest request);
}
