package org.example.xueyu.model.dto.response.social;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 点赞操作响应体（返回最新点赞数）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "点赞操作响应体")
public class LikeResponse {

    @Schema(description = "最新点赞数", example = "13")
    private Integer likeCount;
}
