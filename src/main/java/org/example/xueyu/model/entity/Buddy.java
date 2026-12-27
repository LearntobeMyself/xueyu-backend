package org.example.xueyu.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 社交学习搭子表（社交页好友，区别于互促学习伙伴 partner_relation）
 */
@Data
@TableName("buddy")
@Schema(description = "学习搭子实体")
public class Buddy {

    @TableId(type = IdType.AUTO)
    @Schema(description = "搭子关系ID", example = "1")
    private Long id;

    @Schema(description = "发起方用户ID（13位学号）", example = "2024091204005")
    private String personId;

    @Schema(description = "搭子用户ID（13位学号）", example = "2024091204006")
    private String buddyPersonId;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "添加时间")
    private LocalDateTime createTime;
}
