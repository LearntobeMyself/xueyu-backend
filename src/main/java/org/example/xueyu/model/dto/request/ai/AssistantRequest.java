package org.example.xueyu.model.dto.request.ai;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * AI助理请求体
 */
@Data
@Schema(description = "AI助理请求体")
public class AssistantRequest {

    @NotBlank(message = "问题不能为空")
    @Schema(description = "用户问题", example = "如何提高学习效率？", requiredMode = Schema.RequiredMode.REQUIRED)
    private String question;

    @Schema(description = "会话ID，可选。同一标签页内复用，用于多轮记忆与草稿隔离")
    private String sessionId;
}