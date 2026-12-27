package org.example.xueyu.model.dto.response.reserve;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 预约签到响应体
 */
@Data
@Schema(description = "预约签到响应体")
public class ReserveCheckInResponse {

    @Schema(description = "预约记录ID", example = "5001")
    private Long reserveId;

    @Schema(description = "预约状态", example = "进行中")
    private String status;

    @Schema(description = "签到时间", example = "2024-04-02T13:05:22")
    private LocalDateTime checkInTime;

    @Schema(description = "剩余可用时长（HH:mm:ss）", example = "03:54:38")
    private String remainingTime;
}