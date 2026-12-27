package org.example.xueyu.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 互促学习伙伴请求表
 */
@Data
@TableName("partner_request")
@Schema(description = "学习伙伴请求实体")
public class PartnerRequest {

    @TableId(type = IdType.AUTO)
    @Schema(description = "请求ID", example = "1")
    private Long id;

    @Schema(description = "发起方用户ID（13位数字）", example = "2024091204005")
    private String senderPersonId;

    @Schema(description = "接收方用户ID（13位数字）", example = "2024091204006")
    private String targetPersonId;

    @Schema(description = "请求状态：PENDING/ACCEPTED/REJECTED", example = "PENDING")
    private String status;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "处理时间")
    private LocalDateTime updateTime;
}