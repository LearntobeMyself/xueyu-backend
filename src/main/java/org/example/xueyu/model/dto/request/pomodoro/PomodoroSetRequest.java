package org.example.xueyu.model.dto.request.pomodoro;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 设置番茄钟请求体
 */
@Data
@Schema(description = "设置番茄钟请求体")
public class PomodoroSetRequest {

    @NotNull(message = "番茄钟时长不能为空")
    @Min(value = 1, message = "番茄钟时长至少为1分钟")
    @Max(value = 120, message = "番茄钟时长最多为120分钟")
    @Schema(description = "番茄钟时长（分钟）", example = "25", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer duration;

    @NotNull(message = "休息时长不能为空")
    @Min(value = 1, message = "休息时长至少为1分钟")
    @Max(value = 30, message = "休息时长最多为30分钟")
    @Schema(description = "休息时长（分钟）", example = "5", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer breakDuration;
}