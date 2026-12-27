package org.example.xueyu.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 待办任务表
 */
@Data
@TableName("todo")
@Schema(description = "待办任务实体")
public class Todo {

    @TableId(type = IdType.AUTO)
    @Schema(description = "待办任务ID", example = "1")
    private Long id;

    @Schema(description = "所属用户ID（13位数字）", example = "2024091204005")
    private String personId;

    @Schema(description = "任务标题", example = "完成数学作业")
    private String title;

    @Schema(description = "任务描述", example = "第3章练习题1-10")
    private String description;

    @Schema(description = "截止日期", example = "2025-04-05")
    private LocalDate dueDate;

    @Schema(description = "优先级：HIGH/MEDIUM/LOW", example = "HIGH")
    private String priority;

    @Schema(description = "任务状态：IN_PROGRESS/DONE", example = "IN_PROGRESS")
    private String status;

    @Schema(description = "完成时间（状态为DONE时填充）")
    private LocalDateTime doneTime;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}