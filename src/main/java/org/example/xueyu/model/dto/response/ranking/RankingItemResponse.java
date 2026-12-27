package org.example.xueyu.model.dto.response.ranking;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 排行榜条目响应体（与前端 ranking/list 契约对齐：userId/personId/realName/points/rank）
 */
@Data
@Schema(description = "排行榜条目响应体")
public class RankingItemResponse {

    @Schema(description = "用户ID", example = "1")
    private Long userId;

    @Schema(description = "学号", example = "2024091204005")
    private String personId;

    @Schema(description = "真实姓名", example = "张三")
    private String realName;

    @Schema(description = "赛季积分", example = "1250")
    private Integer points;

    @Schema(description = "排名", example = "1")
    private Integer rank;
}
