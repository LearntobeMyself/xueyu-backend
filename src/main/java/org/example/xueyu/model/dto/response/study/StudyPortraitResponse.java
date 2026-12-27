package org.example.xueyu.model.dto.response.study;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 学习画像响应体。只读聚合，不改学习记录、预约或番茄钟。
 */
@Data
@Schema(description = "学习画像响应体")
public class StudyPortraitResponse {

    @Schema(description = "没有任何可展示的标签和指标时为「正在积累学习记录」")
    private String emptyReason;

    @Schema(description = "标签和四个指标的统计天数", example = "14")
    private Integer windowDays;

    @Schema(description = "趋势图天数", example = "7")
    private Integer rhythmDays;

    private Profile profile;

    private Overview overview;

    @Schema(description = "近 rhythmDays 天的学习记录分钟数，按日期升序")
    private List<RhythmPoint> rhythm;

    private List<Insight> insights;

    private AiEntry ai;

    @Data
    @Schema(description = "学习类型与标签")
    public static class Profile {

        @Schema(description = "画像标题", example = "晚间型学习者")
        private String title;

        @Schema(description = "由已生成标签拼成的说明")
        private String summary;

        private List<Tag> tags;
    }

    @Data
    @Schema(description = "一条行为标签")
    public static class Tag {

        @Schema(description = "维度：TIME/HABIT/SPACE/TASK", example = "TIME")
        private String dimension;

        @Schema(description = "标签代码", example = "EVENING")
        private String code;

        @Schema(description = "标签文案", example = "晚间型")
        private String label;

        @Schema(description = "命中数与样本数")
        private String evidence;
    }

    @Data
    @Schema(description = "四个概览指标")
    public static class Overview {

        @Schema(description = "有学习记录的那些天的平均分钟数")
        private Integer avgFocusMinutes;

        @Schema(description = "近窗口内有学习记录的天数", example = "6")
        private Integer studiedDays;

        @Schema(description = "两小时桶，如 18:00-20:00")
        private String usualPeriod;

        @Schema(description = "晚间最常开始时段、晨间最常开始时段或最常学习时段")
        private String usualPeriodName;

        @Schema(description = "任务完成率，分母为 0 时为 null")
        private BigDecimal taskCompletionRate;

        private Integer taskDoneCount;

        private Integer taskTotalCount;

        @Schema(description = "预约履约率，分母为 0 时为 null")
        private BigDecimal reservationKeepRate;

        private Integer reservationKeptCount;

        private Integer reservationSettledCount;
    }

    @Data
    @Schema(description = "趋势图上的一天")
    public static class RhythmPoint {

        private LocalDate date;

        @Schema(description = "当日学习记录分钟数，无记录为 0")
        private Integer focusMinutes;
    }

    @Data
    @Schema(description = "一条可回溯的洞察")
    public static class Insight {

        @Schema(description = "USUAL_PERIOD、QUIET_ROOM、WINDOW_SEAT、POWER_SEAT 或 WEEKDAY_PATTERN")
        private String code;

        private String text;

        @Schema(description = "命中数/样本数或对应均值")
        private String evidence;
    }

    @Data
    @Schema(description = "供前端确认后再提交给现有 AI 助理的问题摘要")
    public static class AiEntry {

        @Schema(description = "没有标签和比率时为 null。画像接口不调用助理")
        private String suggestedQuestion;
    }
}
