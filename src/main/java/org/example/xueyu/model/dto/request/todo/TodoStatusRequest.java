package org.example.xueyu.model.dto.request.todo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 修改待办任务状态请求体
 */
@Data
@Schema(description = "修改待办任务状态请求体")
public class TodoStatusRequest {

    @NotBlank(message = "状态不能为空")
    @Pattern(regexp = "^(IN_PROGRESS|DONE)$", message = "状态只能是 IN_PROGRESS 或 DONE")
    @Schema(description = "任务状态：IN_PROGRESS/DONE", example = "DONE", requiredMode = Schema.RequiredMode.REQUIRED)
    private String status;
}