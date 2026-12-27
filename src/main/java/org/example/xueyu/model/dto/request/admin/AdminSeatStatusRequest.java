package org.example.xueyu.model.dto.request.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 后台修改座位状态请求体
 */
@Data
@Schema(description = "后台修改座位状态请求体")
public class AdminSeatStatusRequest {

    @NotBlank(message = "座位状态不能为空")
    @Pattern(regexp = "available|paused", message = "座位状态仅支持 available/paused")
    @Schema(description = "目标状态（available=开放，paused=暂停使用）", requiredMode = Schema.RequiredMode.REQUIRED, example = "paused")
    private String status;
}
