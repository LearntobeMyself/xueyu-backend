package org.example.xueyu.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 积分流水表（积分每次变动都会写入一条流水）
 */
@Data
@TableName("points_ledger")
@Schema(description = "积分流水实体")
public class PointsLedger {

    @TableId(type = IdType.AUTO)
    @Schema(description = "流水ID", example = "1")
    private Long id;

    @Schema(description = "用户ID（13位学号）", example = "2024091204005")
    private String personId;

    @Schema(description = "赛季名称", example = "2024春季赛季")
    private String seasonName;

    @Schema(description = "变更类型：增加/扣除", example = "增加")
    private String changeType;

    @Schema(description = "变更积分（正数为增加，负数为扣除）", example = "10")
    private Integer changePoints;

    @Schema(description = "变更后当前积分", example = "1260")
    private Integer currentPoints;

    @Schema(description = "变更原因", example = "完成番茄钟奖励")
    private String reason;

    @Schema(description = "积分业务唯一键", example = "POMODORO_CLOSE:1001")
    private String bizKey;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
