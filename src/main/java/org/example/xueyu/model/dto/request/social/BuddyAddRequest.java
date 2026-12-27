package org.example.xueyu.model.dto.request.social;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 添加学习搭子请求体
 */
@Data
@Schema(description = "添加学习搭子请求体")
public class BuddyAddRequest {

    @NotBlank(message = "对方学号不能为空")
    @Pattern(regexp = "\\d{13}", message = "学号必须为13位数字")
    @Schema(description = "对方学号", requiredMode = Schema.RequiredMode.REQUIRED, example = "2024091204006")
    private String personId;
}
