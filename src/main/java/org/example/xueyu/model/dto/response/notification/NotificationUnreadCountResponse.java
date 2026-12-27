package org.example.xueyu.model.dto.response.notification;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 未读通知总数
 */
@Data
@Schema(description = "未读通知总数")
public class NotificationUnreadCountResponse {

    @Schema(description = "未读通知数量", example = "3")
    private Long unreadCount;
}
