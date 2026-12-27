package org.example.xueyu.model.dto.response.partner;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 发送学习提醒响应体
 */
@Data
@Schema(description = "发送学习提醒响应体")
public class PartnerReminderResponse {

    @Schema(description = "提醒ID", example = "4001")
    private Long reminderId;

    @Schema(description = "发送时间", example = "2024-03-28T11:15:00")
    private LocalDateTime sentTime;
}