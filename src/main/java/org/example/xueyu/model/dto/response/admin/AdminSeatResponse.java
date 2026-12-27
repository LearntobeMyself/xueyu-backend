package org.example.xueyu.model.dto.response.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 后台座位响应体（状态映射为前端 admin 约定的 available/booked/occupied/paused）
 */
@Data
@Schema(description = "后台座位响应体")
public class AdminSeatResponse {

    @Schema(description = "座位ID", example = "101")
    private Integer seatId;

    @Schema(description = "座位编码", example = "E区-01")
    private String seatCode;

    @Schema(description = "所属自习室ID", example = "1")
    private Integer roomId;

    @Schema(description = "所属自习室名称", example = "静音自习室")
    private String roomName;

    @Schema(description = "座位类型：SINGLE/DOUBLE/TALKSEATS", example = "SINGLE")
    private String seatType;

    @Schema(description = "状态：available/booked/occupied/paused", example = "available")
    private String status;

    @Schema(description = "是否带电源", example = "true")
    private Boolean hasPower;

    @Schema(description = "是否靠窗", example = "false")
    private Boolean hasWindow;
}
