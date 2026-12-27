package org.example.xueyu.model.dto.response.partner;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.example.xueyu.model.entity.PartnerReminder;

import java.util.List;

/**
 * 被提醒消息列表响应体
 * 直接使用PartnerReminder实体类作为列表元素
 */
@Data
@Schema(description = "被提醒消息列表响应体")
public class PartnerReminderListResponse {

    @Schema(description = "提醒消息列表")
    private List<PartnerReminder> data;
}