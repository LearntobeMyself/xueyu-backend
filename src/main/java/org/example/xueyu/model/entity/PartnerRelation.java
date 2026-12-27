package org.example.xueyu.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 互促学习伙伴关系表
 */
@Data
@TableName("partner_relation")
@Schema(description = "学习伙伴关系实体")
public class PartnerRelation {

    @TableId(type = IdType.AUTO)
    @Schema(description = "伙伴关系ID", example = "1")
    private Long id;

    @Schema(description = "当前用户ID（13位数字）", example = "2024091204005")
    private String personId;

    @Schema(description = "伙伴用户ID（13位数字）", example = "2024091204006")
    private String partnerPersonId;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "建立时间")
    private LocalDateTime createTime;
}