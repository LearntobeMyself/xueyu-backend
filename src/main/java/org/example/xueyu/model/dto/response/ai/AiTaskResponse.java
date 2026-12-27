package org.example.xueyu.model.dto.response.ai;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Schema(description = "AI任务状态与结果")
public class AiTaskResponse {

    private String requestId;
    private String type;
    private String status;
    private JsonNode result;
    private String errorCode;
    private LocalDateTime createdAt;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    private LocalDateTime expiresAt;
}
