package org.example.xueyu.model.dto.response.social;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 分享评论响应体
 */
@Data
@Schema(description = "分享评论响应体")
public class ShareCommentResponse {

    @Schema(description = "评论ID", example = "1")
    private Long commentId;

    @Schema(description = "分享ID", example = "1")
    private Long shareId;

    @Schema(description = "评论人学号", example = "2024091204006")
    private String personId;

    @Schema(description = "评论人姓名", example = "李四")
    private String realName;

    @Schema(description = "评论内容", example = "写得很详细，收藏了")
    private String content;

    @Schema(description = "评论时间", example = "2026-09-22T11:00:00")
    private LocalDateTime createTime;
}
