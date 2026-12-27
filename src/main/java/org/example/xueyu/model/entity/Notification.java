package org.example.xueyu.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 站内通知/提醒表（伙伴请求、学习提醒、勋章发放、信用变更等统一入口）
 */
@Data
@TableName("notification")
@Schema(description = "站内通知实体")
public class Notification {

    @TableId(type = IdType.AUTO)
    @Schema(description = "通知ID", example = "1")
    private Long id;

    @Schema(description = "接收人用户ID（13位学号）", example = "2024091204005")
    private String personId;

    @Schema(description = "通知类型：PARTNER_REQUEST/PARTNER_REMINDER/MEDAL/CREDIT/SYSTEM", example = "PARTNER_REMINDER")
    private String type;

    @Schema(description = "通知标题", example = "收到一条学习提醒")
    private String title;

    @Schema(description = "通知内容", example = "李四提醒你：该去学习啦")
    private String content;

    @Schema(description = "关联业务ID（如伙伴关系ID/勋章ID）", example = "12")
    private Long relatedId;

    @Schema(description = "是否已读：0=未读，1=已读", example = "0")
    private Integer isRead;

    @Schema(description = "重要通知业务幂等键，普通通知为空")
    private String bizKey;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
