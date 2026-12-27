package org.example.xueyu.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 伙伴学习提醒表
 */
@Data
@TableName("partner_reminder")
@Schema(description = "伙伴学习提醒实体")
public class PartnerReminder {

    @TableId(type = IdType.AUTO)
    @Schema(description = "提醒ID", example = "1")
    private Long id;

    @Schema(description = "伙伴关系ID", example = "1001")
    private Long partnerId;

    @Schema(description = "发送方用户ID（13位数字）", example = "2024091204005")
    private String senderPersonId;

    @Schema(description = "接收方用户ID（13位数字）", example = "2024091204006")
    private String receiverPersonId;

    @Schema(description = "提醒内容", example = "该学习了，一起加油！")
    private String content;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "发送时间")
    private LocalDateTime sentTime;
}