package org.example.xueyu.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户勋章分配表
 */
@Data
@TableName("medal_assignment")
@Schema(description = "用户勋章分配实体")
public class MedalAssignment {

    @TableId(type = IdType.AUTO)
    @Schema(description = "分配记录ID", example = "1")
    private Long id;

    @Schema(description = "用户ID（13位数字）", example = "2024091204005")
    private String personId;

    @Schema(description = "勋章ID", example = "1")
    private Long medalId;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "分配时间")
    private LocalDateTime assignTime;
}