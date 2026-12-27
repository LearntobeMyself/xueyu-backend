package org.example.xueyu.model.dto.request.partner;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 处理互促学习伙伴请求请求体
 */
@Data
@Schema(description = "处理互促学习伙伴请求请求体")
public class PartnerStatusRequest {

    @NotBlank(message = "操作不能为空")
    @Pattern(regexp = "^(ACCEPT|REJECT)$", message = "操作只能是 ACCEPT 或 REJECT")
    @Schema(description = "操作：ACCEPT（同意）或 REJECT（拒绝）", example = "ACCEPT", requiredMode = Schema.RequiredMode.REQUIRED)
    private String action;
}