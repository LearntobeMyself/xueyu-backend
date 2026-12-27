package org.example.xueyu.model.dto.request.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 后台更新公告请求体
 */
@Data
@Schema(description = "后台更新公告请求体")
public class AnnouncementUpdateRequest {

    @NotBlank(message = "公告标题不能为空")
    @Size(max = 100, message = "公告标题不能超过100字")
    @Schema(description = "公告标题", requiredMode = Schema.RequiredMode.REQUIRED, example = "图书馆开放时间调整")
    private String title;

    @NotBlank(message = "公告内容不能为空")
    @Schema(description = "公告内容", requiredMode = Schema.RequiredMode.REQUIRED)
    private String content;
}
