package org.example.xueyu.model.dto.request.partner;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 发送伙伴请求请求体
 */
@Data
@Schema(description = "发送伙伴请求请求体")
public class PartnerRequest {

    @NotBlank(message = "目标用户ID不能为空")
    @Pattern(regexp = "^\\d{13}$", message = "目标用户ID必须为13位纯数字")
    @Schema(description = "目标用户ID（13位数字）", example = "2024091204006", requiredMode = Schema.RequiredMode.REQUIRED)
    private String targetPersonId;
}