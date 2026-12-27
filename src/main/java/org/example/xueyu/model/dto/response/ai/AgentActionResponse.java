package org.example.xueyu.model.dto.response.ai;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Schema(description = "Agent 写操作草稿详情")
public class AgentActionResponse {

    private String actionId;
    private String requestId;
    private String type;
    private String status;
    private String summary;
    private JsonNode payload;
    private JsonNode result;
    private Integer expiresIn;
    private LocalDateTime expiresAt;
    private LocalDateTime createdAt;
    private LocalDateTime confirmedAt;
    private LocalDateTime cancelledAt;
    private LocalDateTime executedAt;
}
