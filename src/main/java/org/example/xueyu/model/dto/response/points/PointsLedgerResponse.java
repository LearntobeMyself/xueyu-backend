package org.example.xueyu.model.dto.response.points;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 积分流水条目响应体
 */
@Data
@Schema(description = "积分流水条目响应体")
public class PointsLedgerResponse {

    @Schema(description = "流水ID", example = "1")
    private Long ledgerId;

    @Schema(description = "赛季名称", example = "2024春季赛季")
    private String seasonName;

    @Schema(description = "变更类型：增加/扣除", example = "增加")
    private String changeType;

    @Schema(description = "变更积分（正数增加，负数扣除）", example = "10")
    private Integer changePoints;

    @Schema(description = "变更后当前积分", example = "1260")
    private Integer currentPoints;

    @Schema(description = "变更原因", example = "完成番茄钟奖励")
    private String reason;

    @Schema(description = "发生时间", example = "2026-09-22T10:30:00")
    private LocalDateTime createTime;
}
