package org.example.xueyu.model.dto.response.room;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 座位详情响应体
 */
@Data
@Schema(description = "座位详情响应体")
public class SeatDetailResponse {

    @Schema(description = "座位ID", example = "101")
    private Integer seatId;

    @Schema(description = "座位编码", example = "E区-01")
    private String seatCode;

    @Schema(description = "所属自习室ID", example = "1")
    private Integer roomId;

    @Schema(description = "自习室名称", example = "静音自习室")
    private String roomName;

    @Schema(description = "座位状态：1=空闲，0=不可用", example = "0")
    private Integer status;

    @Schema(description = "是否带电源", example = "true")
    private Boolean hasPower;

    @Schema(description = "是否靠窗", example = "false")
    private Boolean hasWindow;

    @Schema(description = "今天的预约日程")
    private List<ScheduleItem> todaySchedule;

    @Schema(description = "明天的预约日程")
    private List<ScheduleItem> tomorrowSchedule;

    /**
     * 预约日程项（内部类）
     * 从Reservation实体中提取并拼接
     */
    @Data
    @Schema(description = "预约日程项")
    public static class ScheduleItem {

        @Schema(description = "开始时间", example = "08:00")
        private String startTime;

        @Schema(description = "结束时间", example = "12:00")
        private String endTime;

        @Schema(description = "状态：reserved=已预约", example = "reserved")
        private String status;
    }
}