package org.example.xueyu.model.dto.response.todo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 新增待办任务响应体
 */
@Data
@Schema(description = "新增待办任务响应体")
public class TodoCreateResponse {

    @Schema(description = "待办任务ID", example = "1001")
    private Long todoId;

    @Schema(description = "任务状态", example = "IN_PROGRESS")
    private String status;

    @Schema(description = "创建时间", example = "2024-04-02T14:30:00")
    private LocalDateTime createTime;
}