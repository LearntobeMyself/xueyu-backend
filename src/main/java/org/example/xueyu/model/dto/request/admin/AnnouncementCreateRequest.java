package org.example.xueyu.model.dto.request.admin;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Schema(description = "公告创建请求体")
public class AnnouncementCreateRequest {

    @NotBlank(message = "公告标题不能为空")
    @Schema(description = "公告标题", example = "系统维护通知", requiredMode = Schema.RequiredMode.REQUIRED)
    private String title;

    @NotBlank(message = "公告内容不能为空")
    @Schema(description = "公告内容", example = "将于3月30日22:00-23:00进行系统升级，期间自习室预约功能暂停", requiredMode = Schema.RequiredMode.REQUIRED)
    private String content;

    @NotNull(message = "发布时间不能为空")
    @Schema(description = "发布时间（必须在当前时间之后）", example = "2024-03-28 14:00:00", requiredMode = Schema.RequiredMode.REQUIRED)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime publishTime;
}
