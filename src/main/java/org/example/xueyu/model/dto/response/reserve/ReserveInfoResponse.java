package org.example.xueyu.model.dto.response.reserve;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 预约列表响应体
 */
@Data
@Schema(description = "预约列表响应体")
public class ReserveInfoResponse {
    /**
     * 预约信息
     * 从Reservation实体提取，并关联Seat和StudyRoom获取roomId和roomName
     */
        @Schema(description = "预约记录ID", example = "5001")
        private Long reserveId;

        @Schema(description = "座位ID", example = "101")
        private Integer seatId;

        @Schema(description = "自习室ID", example = "1")
        private Integer roomId;

        @Schema(description = "自习室名称", example = "静音自习室")
        private String roomName;

        @Schema(description = "预约日期", example = "2024-03-28")
        private LocalDate reserveDate;

        @Schema(description = "开始时间", example = "13:00")
        private String startTime;

        @Schema(description = "结束时间", example = "17:00")
        private String endTime;

        @Schema(description = "预约状态", example = "进行中")
        private String status;

        @Schema(description = "预约参与人列表", example = "[\"2024091204005\", \"2024091204006\"]")
        private List<String> userList;

        @Schema(description = "创建时间", example = "2024-03-27T15:20:00")
        private LocalDateTime createTime;

        @Schema(description = "签到时间", example = "2024-04-02T13:05:22")
        private LocalDateTime checkInTime;

        @Schema(description = "签退时间", example = "null")
        private LocalDateTime checkOutTime;
}