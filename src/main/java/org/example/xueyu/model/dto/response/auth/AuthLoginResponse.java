package org.example.xueyu.model.dto.response.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 用户登录响应体
 */
@Data
@Schema(description = "用户登录响应体")
public class AuthLoginResponse {

    @Schema(description = "访问令牌", example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.xxxxx")
    private String accessToken;

    @Schema(description = "刷新令牌（用于访问令牌过期后换新）", example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.yyyyy")
    private String refreshToken;

    @Schema(description = "令牌过期时间（秒）", example = "7200")
    private Integer expiresIn;

    @Schema(description = "刷新令牌过期时间（秒）", example = "604800")
    private Integer refreshExpiresIn;

    @Schema(description = "学号/工号", example = "2024091204005")
    private String personId;

    @Schema(description = "用户角色", example = "普通用户")
    private String role;
}