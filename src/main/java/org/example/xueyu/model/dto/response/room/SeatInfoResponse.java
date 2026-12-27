package org.example.xueyu.model.dto.response.room;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 座位列表响应体
 */
@Data
@Schema(description = "座位列表响应体")
public class SeatInfoResponse {
    /**
     * 座位信息
     * 从Seat实体提取，并关联StudyRoom获取roomName
     */
        @Schema(description = "座位ID", example = "101")
        private Integer seatId;

        @Schema(description = "座位编码", example = "E区-01")
        private String seatCode;

        @Schema(description = "所属自习室ID", example = "1")
        private Integer roomId;

        @Schema(description = "自习室名称", example = "静音自习室")
        private String roomName;

        @Schema(description = "座位类型：SINGLE/DOUBLE/TALKSEATS", example = "SINGLE")
        private String seatType;

        @Schema(description = "座位状态：1=空闲，0=不可用", example = "1")
        private Integer status;

        @Schema(description = "是否带电源", example = "true")
        private Boolean hasPower;

        @Schema(description = "是否靠窗", example = "false")
        private Boolean hasWindow;
}