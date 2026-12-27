package org.example.xueyu.model.dto.request.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 后台修改自习室状态请求体
 */
@Data
@Schema(description = "后台修改自习室状态请求体")
public class AdminRoomStatusRequest {

    @NotBlank(message = "房间状态不能为空")
    @Pattern(regexp = "open|closed|maintenance", message = "房间状态仅支持 open/closed/maintenance")
    @Schema(description = "目标状态", requiredMode = Schema.RequiredMode.REQUIRED, example = "maintenance")
    private String status;
}
