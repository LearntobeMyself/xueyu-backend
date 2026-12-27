package org.example.xueyu.model.dto.request.study;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 上报学习记录请求体
 */
@Data
@Schema(description = "上报学习记录请求体")
public class StudyRecordRequest {

    @NotNull(message = "学习时长不能为空")
    @Min(value = 1, message = "学习时长至少1分钟")
    @Max(value = 1440, message = "单次上报不能超过1440分钟")
    @Schema(description = "本次学习时长（分钟）", requiredMode = Schema.RequiredMode.REQUIRED, example = "25")
    private Integer duration;

    @Min(value = 0, message = "番茄钟数量不能为负数")
    @Schema(description = "本次完成的番茄钟数量", example = "1")
    private Integer completedPomodoros;
}
