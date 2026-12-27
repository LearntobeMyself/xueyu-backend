package org.example.xueyu.model.dto.response.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 后台仪表盘统计响应体
 */
@Data
@Schema(description = "后台仪表盘统计响应体")
public class AdminDashboardResponse {

    @Schema(description = "用户总数", example = "128")
    private Long totalUsers;

    @Schema(description = "自习室总数", example = "5")
    private Long totalRooms;

    @Schema(description = "开放中的自习室数", example = "4")
    private Long openRooms;

    @Schema(description = "座位总数", example = "210")
    private Long totalSeats;

    @Schema(description = "可用座位数", example = "188")
    private Long availableSeats;

    @Schema(description = "今日预约数", example = "46")
    private Long todayReservations;

    @Schema(description = "待开始预约数（今日）", example = "30")
    private Long pendingReservations;

    @Schema(description = "进行中预约数（今日）", example = "12")
    private Long inUseReservations;

    @Schema(description = "累计已完成预约数", example = "890")
    private Long completedReservations;

    @Schema(description = "累计已取消预约数", example = "45")
    private Long cancelledReservations;

    @Schema(description = "累计爽约数", example = "8")
    private Long noShowReservations;

    @Schema(description = "平均信用分", example = "96.5")
    private BigDecimal avgCreditScore;
}
