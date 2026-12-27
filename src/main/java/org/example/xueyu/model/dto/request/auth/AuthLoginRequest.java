package org.example.xueyu.model.dto.request.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 用户登录请求体
 */
@Data
@Schema(description = "用户登录请求体")
public class AuthLoginRequest {

    @NotBlank(message = "学号/工号不能为空")
    @Pattern(regexp = "^\\d{13}$", message = "学号/工号必须为13位纯数字")
    @Schema(description = "学号/工号，13位纯数字", example = "2024091204005", requiredMode = Schema.RequiredMode.REQUIRED)
    private String personId;

    @NotBlank(message = "密码不能为空")
    @Size(min = 8, max = 20, message = "密码长度必须在8-20位之间")
    @Schema(description = "密码，8-20位", example = "SecurePass123", requiredMode = Schema.RequiredMode.REQUIRED)
    private String password;
}