package org.example.xueyu.model.dto.request.todo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.time.LocalDate;

/**
 * 新增待办任务请求体
 */
@Data
@Schema(description = "新增待办任务请求体")
public class TodoCreateRequest {

    @NotBlank(message = "任务标题不能为空")
    @Schema(description = "任务标题", example = "完成作业", requiredMode = Schema.RequiredMode.REQUIRED)
    private String title;

    @Schema(description = "任务描述", example = "完成数学作业第1-10题")
    private String description;

    @NotNull(message = "截止日期不能为空")
    @Schema(description = "截止日期", example = "2024-03-30", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDate dueDate;

    @Pattern(regexp = "^(HIGH|MEDIUM|LOW)$", message = "优先级只能是 HIGH/MEDIUM/LOW")
    @Schema(description = "优先级：HIGH/MEDIUM/LOW", example = "HIGH", requiredMode = Schema.RequiredMode.REQUIRED)
    private String priority;
}