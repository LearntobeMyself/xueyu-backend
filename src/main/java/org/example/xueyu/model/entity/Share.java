package org.example.xueyu.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 知识分享表
 */
@Data
@TableName("share")
@Schema(description = "知识分享实体")
public class Share {

    @TableId(type = IdType.AUTO)
    @Schema(description = "分享ID", example = "1")
    private Long id;

    @Schema(description = "作者用户ID（13位学号）", example = "2024091204005")
    private String personId;

    @Schema(description = "分享标题", example = "高数期末复习经验")
    private String title;

    @Schema(description = "分享内容")
    private String content;

    @Schema(description = "分享类型：EXPERIENCE/NOTE/QUESTION/RESOURCE", example = "EXPERIENCE")
    private String type;

    @Schema(description = "标签（JSON数组：[\"高数\",\"复习\"]）")
    private String tags;

    @Schema(description = "点赞数", example = "12")
    private Integer likeCount;

    @Schema(description = "评论数", example = "3")
    private Integer commentCount;

    @Schema(description = "审核状态：PENDING/APPROVED/REJECTED", example = "APPROVED")
    private String auditStatus;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
