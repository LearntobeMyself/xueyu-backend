package org.example.xueyu.model.dto.request.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 后台新增自习室请求体
 */
@Data
@Schema(description = "后台新增自习室请求体")
public class AdminRoomCreateRequest {

    @NotBlank(message = "自习室名称不能为空")
    @Schema(description = "自习室名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "静音自习室C区")
    private String roomName;

    @NotBlank(message = "校区不能为空")
    @Schema(description = "校区", requiredMode = Schema.RequiredMode.REQUIRED, example = "主校区")
    private String campus;

    @NotBlank(message = "地址不能为空")
    @Schema(description = "详细地址", requiredMode = Schema.RequiredMode.REQUIRED, example = "图书馆五楼东侧")
    private String address;

    @Schema(description = "开放时间", example = "08:00-22:00")
    private String openTime;

    @NotNull(message = "总座位数不能为空")
    @Min(value = 1, message = "总座位数至少为1")
    @Schema(description = "总座位数", requiredMode = Schema.RequiredMode.REQUIRED, example = "40")
    private Integer totalSeats;

    @NotBlank(message = "自习室类型不能为空")
    @Schema(description = "自习室类型：SILENT/COMPUTER/DISCUSSION", requiredMode = Schema.RequiredMode.REQUIRED, example = "SILENT")
    private String roomType;

    @Schema(description = "自习室描述")
    private String description;
}
