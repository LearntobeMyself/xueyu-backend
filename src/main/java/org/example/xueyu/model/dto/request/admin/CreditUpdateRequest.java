package org.example.xueyu.model.dto.request.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 信用分修改请求体
 */
@Data
@Schema(description = "信用分修改请求体")
public class CreditUpdateRequest {

    @NotBlank(message = "用户ID不能为空")
    @Pattern(regexp = "^\\d{13}$", message = "用户ID必须为13位纯数字")
    @Schema(description = "用户ID（13位数字）", example = "2024091204005", requiredMode = Schema.RequiredMode.REQUIRED)
    private String personId;

    @NotNull(message = "变更分数不能为空")
    @Schema(description = "变更分数（可正可负，负值表示扣分）", example = "-10", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer changeScore;

    @NotBlank(message = "原因不能为空")
    @Schema(description = "扣分原因", example = "未按时到场", requiredMode = Schema.RequiredMode.REQUIRED)
    private String reason;
}