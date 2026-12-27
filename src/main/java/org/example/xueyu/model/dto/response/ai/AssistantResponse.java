package org.example.xueyu.model.dto.response.ai;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * AI助理响应体
 */
@Data
@Schema(description = "AI助理响应体")
public class AssistantResponse {

    @Schema(description = "AI回答", example = "提高学习效率的方法有很多，比如使用番茄工作法、制定明确的学习目标、保持专注、定期休息等。")
    private String answer;
}