package org.example.xueyu.model.dto.request.social;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 发表分享评论请求体
 */
@Data
@Schema(description = "发表分享评论请求体")
public class ShareCommentRequest {

    @NotBlank(message = "评论内容不能为空")
    @Size(max = 500, message = "评论内容不能超过500字")
    @Schema(description = "评论内容", requiredMode = Schema.RequiredMode.REQUIRED, example = "写得很详细，收藏了")
    private String content;
}
