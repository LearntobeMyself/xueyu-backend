package org.example.xueyu.model.dto.response.social;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 发布知识分享响应体
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "发布知识分享响应体")
public class ShareCreateResponse {

    @Schema(description = "新分享ID", example = "8")
    private Long shareId;
}
