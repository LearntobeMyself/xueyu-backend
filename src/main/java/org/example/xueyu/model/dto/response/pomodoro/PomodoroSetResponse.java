package org.example.xueyu.model.dto.response.pomodoro;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 设置番茄钟响应体
 */
@Data
@Schema(description = "设置番茄钟响应体")
public class PomodoroSetResponse {

    @Schema(description = "番茄钟ID", example = "4001")
    private Long pomodoroId;

    @Schema(description = "开始时间", example = "2024-03-27T15:20:00")
    private LocalDateTime startTime;

    @Schema(description = "番茄钟时长（分钟）", example = "25")
    private Integer duration;

    @Schema(description = "休息时长（分钟）", example = "5")
    private Integer breakDuration;
}