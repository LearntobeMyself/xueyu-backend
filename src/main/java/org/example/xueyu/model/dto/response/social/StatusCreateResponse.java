package org.example.xueyu.model.dto.response.social;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 发布学习状态响应体
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "发布学习状态响应体")
public class StatusCreateResponse {

    @Schema(description = "新状态ID", example = "6")
    private Long statusId;
}
