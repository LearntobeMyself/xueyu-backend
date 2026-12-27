package org.example.xueyu.model.dto.response.social;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 知识分享响应体
 */
@Data
@Schema(description = "知识分享响应体")
public class ShareResponse {

    @Schema(description = "分享ID", example = "1")
    private Long shareId;

    @Schema(description = "作者学号", example = "2024091204005")
    private String personId;

    @Schema(description = "作者姓名", example = "张三")
    private String realName;

    @Schema(description = "分享标题", example = "高数期末复习经验")
    private String title;

    @Schema(description = "分享内容")
    private String content;

    @Schema(description = "分享类型", example = "EXPERIENCE")
    private String type;

    @Schema(description = "标签列表", example = "[\"高数\",\"复习\"]")
    private List<String> tags;

    @Schema(description = "点赞数", example = "12")
    private Integer likeCount;

    @Schema(description = "评论数", example = "3")
    private Integer commentCount;

    @Schema(description = "当前用户是否已点赞", example = "false")
    private Boolean likedByMe;

    @Schema(description = "审核状态：PENDING/APPROVED/REJECTED", example = "APPROVED")
    private String auditStatus;

    @Schema(description = "发布时间", example = "2026-09-22T10:30:00")
    private LocalDateTime createTime;
}
