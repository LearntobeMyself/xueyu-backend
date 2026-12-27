package org.example.xueyu.model.dto.response.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 后台自习室响应体（状态映射为前端 admin 约定的 open/closed/maintenance）
 */
@Data
@Schema(description = "后台自习室响应体")
public class AdminRoomResponse {

    @Schema(description = "自习室ID", example = "1")
    private Integer roomId;

    @Schema(description = "自习室名称", example = "静音自习室")
    private String roomName;

    @Schema(description = "校区", example = "主校区")
    private String campus;

    @Schema(description = "详细地址", example = "图书馆二楼东侧")
    private String address;

    @Schema(description = "开放时间", example = "08:00-22:00")
    private String openTime;

    @Schema(description = "总座位数", example = "50")
    private Integer totalSeats;

    @Schema(description = "空闲座位数", example = "32")
    private Integer freeSeats;

    @Schema(description = "状态：open/closed/maintenance", example = "open")
    private String status;

    @Schema(description = "自习室类型：SILENT/COMPUTER/DISCUSSION", example = "SILENT")
    private String roomType;

    @Schema(description = "自习室描述")
    private String description;
}
