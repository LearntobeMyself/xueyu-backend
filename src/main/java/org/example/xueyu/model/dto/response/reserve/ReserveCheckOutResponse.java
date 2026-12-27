package org.example.xueyu.model.dto.response.reserve;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 预约签退响应体
 */
@Data
@Schema(description = "预约签退响应体")
public class ReserveCheckOutResponse {

    @Schema(description = "预约记录ID", example = "5001")
    private Long reserveId;

    @Schema(description = "预约状态", example = "已结束")
    private String status;

    @Schema(description = "签到时间", example = "2024-04-02T13:05:22")
    private LocalDateTime checkInTime;

    @Schema(description = "签退时间（精准记录）", example = "2024-04-02T16:58:40")
    private LocalDateTime checkOutTime;

    @Schema(description = "实际使用时长（HH:mm:ss）", example = "03:53:18")
    private String actualDuration;
}