package org.example.xueyu.model.dto.response.todo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 修改待办任务状态响应体
 */
@Data
@Schema(description = "修改待办任务状态响应体")
public class TodoStatusResponse {

    @Schema(description = "待办任务ID", example = "1001")
    private Long todoId;

    @Schema(description = "新状态", example = "DONE")
    private String newStatus;

    @Schema(description = "完成时间（状态为DONE时记录，IN_PROGRESS时为null）", example = "2024-04-02T17:20:35")
    private LocalDateTime doneTime;
}