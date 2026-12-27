package org.example.xueyu.model.dto.request.pomodoro;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 关闭番茄钟请求体
 */
@Data
@Schema(description = "关闭番茄钟请求体")
public class PomodoroCloseRequest {

    @NotNull(message = "番茄钟ID不能为空")
    @Schema(description = "番茄钟ID", example = "4001", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long pomodoroId;
}