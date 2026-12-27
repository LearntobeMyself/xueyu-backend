package org.example.xueyu.model.dto.response.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 后台统计单日条目响应体
 */
@Data
@Schema(description = "后台统计单日条目响应体")
public class AdminStatisticsItem {

    @Schema(description = "日期", example = "2026-09-22")
    private LocalDate date;

    @Schema(description = "当日预约数", example = "46")
    private Long reservations;

    @Schema(description = "当日签到数", example = "40")
    private Long checkIns;

    @Schema(description = "当日爽约数", example = "2")
    private Long noShows;

    @Schema(description = "当日学习总时长（小时，按签退实际时长汇总）", example = "132.5")
    private BigDecimal studyHours;
}
