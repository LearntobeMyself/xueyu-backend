package org.example.xueyu.model.dto.response.notification;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 站内通知响应体
 */
@Data
@Schema(description = "站内通知响应体")
public class NotificationResponse {

    @Schema(description = "通知ID", example = "1")
    private Long notificationId;

    @Schema(description = "通知类型：PARTNER_REQUEST/PARTNER_REMINDER/MEDAL/CREDIT/SYSTEM", example = "PARTNER_REMINDER")
    private String type;

    @Schema(description = "通知标题", example = "收到一条学习提醒")
    private String title;

    @Schema(description = "通知内容", example = "李四提醒你：该去学习啦")
    private String content;

    @Schema(description = "关联业务ID", example = "12")
    private Long relatedId;

    @Schema(description = "是否已读", example = "false")
    private Boolean isRead;

    @Schema(description = "通知时间", example = "2026-09-22T10:30:00")
    private LocalDateTime createTime;
}
