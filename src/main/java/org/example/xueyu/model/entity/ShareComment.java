package org.example.xueyu.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 知识分享评论表
 */
@Data
@TableName("share_comment")
@Schema(description = "分享评论实体")
public class ShareComment {

    @TableId(type = IdType.AUTO)
    @Schema(description = "评论ID", example = "1")
    private Long id;

    @Schema(description = "分享ID", example = "1")
    private Long shareId;

    @Schema(description = "评论人用户ID（13位学号）", example = "2024091204006")
    private String personId;

    @Schema(description = "评论内容", example = "写得很详细，收藏了")
    private String content;

    @Schema(description = "审核状态：PENDING/APPROVED/REJECTED", example = "APPROVED")
    private String auditStatus;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
