package org.example.xueyu.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 信用分变更记录表
 */
@Data
@TableName("credit_record")
@Schema(description = "信用分变更记录实体")
public class CreditRecord {

    @TableId(type = IdType.AUTO)
    @Schema(description = "记录ID", example = "1")
    private Long id;

    @Schema(description = "用户ID（13位数字）", example = "2024091204005")
    private String personId;

    @Schema(description = "变更类型：扣除/增加", example = "扣除")
    private String changeType;

    @Schema(description = "变更分数（负数为扣除，正数为增加）", example = "-5")
    private Integer changeScore;

    @Schema(description = "变更后当前分数", example = "95")
    private Integer currentScore;

    @Schema(description = "变更原因", example = "预约未签到")
    private String reason;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "是否可申诉：0=否，1=是", example = "1")
    private Integer canAppeal;
}