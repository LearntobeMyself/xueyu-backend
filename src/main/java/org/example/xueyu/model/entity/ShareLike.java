package org.example.xueyu.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 知识分享点赞表（一人一赞）
 */
@Data
@TableName("share_like")
@Schema(description = "分享点赞实体")
public class ShareLike {

    @TableId(type = IdType.AUTO)
    @Schema(description = "点赞记录ID", example = "1")
    private Long id;

    @Schema(description = "分享ID", example = "1")
    private Long shareId;

    @Schema(description = "点赞人用户ID（13位学号）", example = "2024091204006")
    private String personId;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "点赞时间")
    private LocalDateTime createTime;
}
