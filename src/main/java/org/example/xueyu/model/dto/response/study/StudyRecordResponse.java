package org.example.xueyu.model.dto.response.study;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;

/**
 * 学习记录响应体（与前端 StudyRecord 类型对齐：id/userId/date/duration/completedPomodoros）
 */
@Data
@Schema(description = "学习记录响应体")
public class StudyRecordResponse {

    @Schema(description = "记录ID", example = "1")
    private Long id;

    @Schema(description = "用户ID", example = "1")
    private Long userId;

    @Schema(description = "学习日期", example = "2026-09-22")
    private LocalDate date;

    @Schema(description = "学习时长（分钟）", example = "120")
    private Integer duration;

    @Schema(description = "完成番茄钟数量", example = "4")
    private Integer completedPomodoros;
}
