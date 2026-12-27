package org.example.xueyu.controller;

import org.example.xueyu.common.result.ApiResult;
import org.example.xueyu.common.constant.MessageConstant;
import org.example.xueyu.common.exception.BusinessException;
import org.example.xueyu.common.result.ResultCode;
import org.example.xueyu.config.JwtAuthenticationFilter;
import org.example.xueyu.model.dto.request.auth.AuthRegisterRequest;
import org.example.xueyu.model.dto.request.auth.AuthLoginRequest;
import org.example.xueyu.model.dto.request.auth.AuthRefreshRequest;
import org.example.xueyu.model.dto.response.auth.AuthLoginResponse;
import org.example.xueyu.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.context.SecurityContextHolder;

@RestController
@RequestMapping("/auth")
@Tag(name = "认证相关接口", description = "用户注册、登录、登出等操作")
public class AuthController {

    @Autowired
    private UserService userService;

    /**
     * 2.1 用户注册接口
     */
    @PostMapping("/register")
    @Operation(summary = "用户注册", description = "匿名访问，无权限限制")
    public ApiResult<String> register(@Valid @RequestBody AuthRegisterRequest request) {
        userService.register(request);
        return ApiResult.success(MessageConstant.REGISTER_SUCCESS);
    }

    /**
     * 2.2 用户登录接口
     */
    @PostMapping("/login")
    @Operation(summary = "用户登录", description = "匿名访问，无权限限制")
    public ApiResult<AuthLoginResponse> login(@Valid @RequestBody AuthLoginRequest request) {
        AuthLoginResponse response = userService.login(request);
        return ApiResult.success(MessageConstant.LOGIN_SUCCESS, response);
    }

    /**
     * 2.3 刷新令牌接口
     */
    @PostMapping("/refresh")
    @Operation(summary = "刷新令牌", description = "匿名访问，携带登录时下发的 refreshToken 换取新的双令牌")
    public ApiResult<AuthLoginResponse> refresh(@Valid @RequestBody AuthRefreshRequest request) {
        AuthLoginResponse response = userService.refresh(request);
        return ApiResult.success(MessageConstant.LOGIN_SUCCESS, response);
    }

    /**
     * 2.4 用户登出接口
     */
    @PostMapping("/logout")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "用户登出", description = "普通用户/管理员，需要携带Token")

    public ApiResult<String> logout(HttpServletRequest request) {
        Object tokenAttr = request.getAttribute(JwtAuthenticationFilter.CURRENT_JWT_TOKEN_ATTR);
        if (!(tokenAttr instanceof String token) || token.isBlank()) {
            throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "未授权：缺少Token内容");
        }
        userService.logout(token);
        // 由于这是JWT无状态体系，这里清理当前请求上下文（安全上下文不影响后端已登出token的校验逻辑）
        SecurityContextHolder.clearContext();

        return ApiResult.success(MessageConstant.LOGOUT_SUCCESS);
    }
}
