package org.example.xueyu.model.dto.request.social;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 发布知识分享请求体
 */
@Data
@Schema(description = "发布知识分享请求体")
public class ShareCreateRequest {

    @NotBlank(message = "标题不能为空")
    @Size(max = 100, message = "标题不能超过100字")
    @Schema(description = "分享标题", requiredMode = Schema.RequiredMode.REQUIRED, example = "高数期末复习经验")
    private String title;

    @NotBlank(message = "内容不能为空")
    @Size(max = 10000, message = "内容不能超过10000字")
    @Schema(description = "分享内容", requiredMode = Schema.RequiredMode.REQUIRED)
    private String content;

    @Size(max = 20, message = "类型长度不合法")
    @Schema(description = "分享类型：EXPERIENCE/NOTE/QUESTION/RESOURCE", example = "EXPERIENCE")
    private String type;

    @Schema(description = "标签列表", example = "[\"高数\",\"复习\"]")
    private List<String> tags;
}
