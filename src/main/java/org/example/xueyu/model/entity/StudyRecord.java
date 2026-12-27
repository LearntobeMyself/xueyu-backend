package org.example.xueyu.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 学习记录表
 */
@Data
@TableName("study_record")
@Schema(description = "学习记录实体")
public class StudyRecord {

    @TableId(type = IdType.AUTO)
    @Schema(description = "记录ID", example = "1")
    private Long id;

    @Schema(description = "用户ID（13位学号）", example = "2024091204005")
    private String personId;

    @Schema(description = "学习日期", example = "2026-09-22")
    private LocalDate studyDate;

    @Schema(description = "学习时长（分钟）", example = "120")
    private Integer duration;

    @Schema(description = "完成番茄钟数量", example = "4")
    private Integer completedPomodoros;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}
