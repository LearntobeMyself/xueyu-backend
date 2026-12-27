package org.example.xueyu.model.dto.request.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * 后台更新自习室请求体（仅更新传入的字段）
 */
@Data
@Schema(description = "后台更新自习室请求体")
public class AdminRoomUpdateRequest {

    @Schema(description = "自习室名称", example = "静音自习室C区")
    private String roomName;

    @Schema(description = "校区", example = "主校区")
    private String campus;

    @Schema(description = "详细地址", example = "图书馆五楼东侧")
    private String address;

    @Schema(description = "开放时间", example = "08:00-22:00")
    private String openTime;

    @Min(value = 1, message = "总座位数至少为1")
    @Schema(description = "总座位数", example = "45")
    private Integer totalSeats;

    @Schema(description = "自习室类型：SILENT/COMPUTER/DISCUSSION", example = "SILENT")
    private String roomType;

    @Schema(description = "自习室描述")
    private String description;
}
