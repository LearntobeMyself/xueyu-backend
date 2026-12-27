package org.example.xueyu.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 番茄钟记录表
 */
@Data
@TableName("pomodoro")
@Schema(description = "番茄钟实体")
public class Pomodoro {

    @TableId(type = IdType.AUTO)
    @Schema(description = "番茄钟ID", example = "1")
    private Long id;

    @Schema(description = "所属用户ID（13位数字）", example = "2024091204005")
    private String personId;

    @Schema(description = "番茄钟时长（分钟）默认25分钟", example = "25")
    private Integer duration;

    @Schema(description = "休息时长（分钟）默认5分钟", example = "5")
    private Integer breakDuration;

    @Schema(description = "开始时间")
    private LocalDateTime startTime;

    @Schema(description = "关闭时间")
    private LocalDateTime closeTime;
}