package org.example.xueyu.model.dto.request.social;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 发布学习状态请求体
 */
@Data
@Schema(description = "发布学习状态请求体")
public class StatusCreateRequest {

    @NotBlank(message = "状态内容不能为空")
    @Size(max = 200, message = "状态内容不能超过200字")
    @Schema(description = "状态内容", requiredMode = Schema.RequiredMode.REQUIRED, example = "正在刷高数题")
    private String status;

    @Size(max = 100, message = "自习室名称过长")
    @Schema(description = "学习地点（自习室名称）", example = "静音自习室")
    private String studyRoom;

    @Size(max = 50, message = "座位号过长")
    @Schema(description = "座位号", example = "E区-01")
    private String seatNumber;
}
