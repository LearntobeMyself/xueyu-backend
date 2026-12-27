package org.example.xueyu.model.dto.response.study;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 学习分析响应体（基于学习记录聚合）
 */
@Data
@Schema(description = "学习分析响应体")
public class StudyAnalysisResponse {

    @Schema(description = "有学习记录的天数", example = "12")
    private Integer totalDays;

    @Schema(description = "累计学习时长（分钟）", example = "1860")
    private Integer totalDurationMinutes;

    @Schema(description = "累计完成番茄钟数", example = "56")
    private Integer totalPomodoros;

    @Schema(description = "日均学习时长（分钟）", example = "155")
    private Integer avgDailyMinutes;

    @Schema(description = "当前连续学习天数", example = "5")
    private Integer currentStreak;

    @Schema(description = "按日明细列表（按日期升序）")
    private List<DailyItem> dailyList;

    /**
     * 单日学习明细
     */
    @Data
    @Schema(description = "单日学习明细")
    public static class DailyItem {

        @Schema(description = "日期", example = "2026-09-22")
        private LocalDate date;

        @Schema(description = "当日学习时长（分钟）", example = "150")
        private Integer duration;

        @Schema(description = "当日完成番茄钟数", example = "6")
        private Integer completedPomodoros;
    }
}
