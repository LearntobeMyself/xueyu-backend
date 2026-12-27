package org.example.xueyu.model.dto.response.ai;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "AI助理轮询结果")
public class AssistantPollResponse {

    private String answer;
    private PendingActionResponse pendingAction;
}
