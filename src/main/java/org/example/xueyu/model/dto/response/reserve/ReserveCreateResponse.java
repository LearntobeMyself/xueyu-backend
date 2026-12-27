package org.example.xueyu.model.dto.response.reserve;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;

/**
 * 创建预约响应体
 */
@Data
@Schema(description = "创建预约响应体")
public class ReserveCreateResponse {

    @Schema(description = "预约记录ID", example = "5001")
    private Long reserveId;

    @Schema(description = "座位ID", example = "101")
    private Integer seatId;

    @Schema(description = "自习室名称", example = "静音自习室")
    private String roomName;

    @Schema(description = "预约日期", example = "2024-03-28")
    private LocalDate reserveDate;

    @Schema(description = "开始时间", example = "13:00")
    private String startTime;

    @Schema(description = "结束时间", example = "17:00")
    private String endTime;

    @Schema(description = "预约状态", example = "未开始")
    private String status;
}