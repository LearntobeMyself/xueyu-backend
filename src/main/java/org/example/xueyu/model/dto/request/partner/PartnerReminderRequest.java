package org.example.xueyu.model.dto.request.partner;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 发送学习提醒请求体
 */
@Data
@Schema(description = "发送学习提醒请求体")
public class PartnerReminderRequest {

    @NotBlank(message = "提醒内容不能为空")
    @Schema(description = "提醒内容", example = "记得复习今天的课程内容哦！", requiredMode = Schema.RequiredMode.REQUIRED)
    private String reminderContent;
}