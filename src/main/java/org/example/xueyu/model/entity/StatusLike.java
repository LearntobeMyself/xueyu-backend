package org.example.xueyu.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学习状态点赞表（一人一赞）
 */
@Data
@TableName("status_like")
@Schema(description = "状态点赞实体")
public class StatusLike {

    @TableId(type = IdType.AUTO)
    @Schema(description = "点赞记录ID", example = "1")
    private Long id;

    @Schema(description = "状态ID", example = "1")
    private Long statusId;

    @Schema(description = "点赞人用户ID（13位学号）", example = "2024091204006")
    private String personId;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "点赞时间")
    private LocalDateTime createTime;
}
