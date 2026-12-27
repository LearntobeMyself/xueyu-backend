package org.example.xueyu.model.dto.response.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 后台预约响应体（状态映射为前端 admin 约定的 pending/in_use/completed/cancelled/no_show）
 */
@Data
@Schema(description = "后台预约响应体")
public class AdminReservationResponse {

    @Schema(description = "预约ID", example = "5001")
    private Long reserveId;

    @Schema(description = "预约人学号", example = "2024091204005")
    private String personId;

    @Schema(description = "预约人姓名", example = "张三")
    private String userName;

    @Schema(description = "座位ID", example = "101")
    private Integer seatId;

    @Schema(description = "座位编码", example = "E区-01")
    private String seatNumber;

    @Schema(description = "自习室ID", example = "1")
    private Integer roomId;

    @Schema(description = "自习室名称", example = "静音自习室")
    private String roomName;

    @Schema(description = "预约日期", example = "2026-09-22")
    private LocalDate date;

    @Schema(description = "开始时间", example = "13:00")
    private String startTime;

    @Schema(description = "结束时间", example = "17:00")
    private String endTime;

    @Schema(description = "状态：pending/in_use/completed/cancelled/no_show", example = "in_use")
    private String status;

    @Schema(description = "创建时间", example = "2026-09-21T15:20:00")
    private LocalDateTime createTime;
}
