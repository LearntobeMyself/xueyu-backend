package org.example.xueyu.model.dto.request.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 刷新令牌请求体
 */
@Data
@Schema(description = "刷新令牌请求体")
public class AuthRefreshRequest {

    @NotBlank(message = "刷新令牌不能为空")
    @Schema(description = "登录时下发的刷新令牌", requiredMode = Schema.RequiredMode.REQUIRED)
    private String refreshToken;
}
