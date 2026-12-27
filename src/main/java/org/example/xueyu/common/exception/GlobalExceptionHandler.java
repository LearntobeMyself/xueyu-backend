package org.example.xueyu.common.exception;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.xueyu.common.result.ApiResult;
import org.example.xueyu.common.result.ResultCode;
import lombok.extern.slf4j.Slf4j;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    public GlobalExceptionHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * 处理业务异常
     */
    @ExceptionHandler(BusinessException.class)
    public ApiResult<Void> handleBusinessException(BusinessException e) {
        log.error("业务异常：{}", e.getMessage(), e);
        return ApiResult.error(e.getCode(), e.getMessage());
    }

    /**
     * 处理参数验证异常
     */
    @ExceptionHandler(org.springframework.validation.BindException.class)
    public ApiResult<Void> handleBindException(org.springframework.validation.BindException e) {
        log.error("参数验证异常：{}", e.getMessage(), e);
        String errorMessage = e.getBindingResult().getFieldError().getDefaultMessage();
        return ApiResult.error(ResultCode.BAD_REQUEST.getCode(), errorMessage);
    }

    /**
     * 处理其他异常
     */
    @ExceptionHandler(Exception.class)
    public ApiResult<Void> handleException(Exception e) {
        log.error("系统异常：{}", e.getMessage(), e);
        return ApiResult.error(ResultCode.INTERNAL_SERVER_ERROR.getCode(), ResultCode.INTERNAL_SERVER_ERROR.getMessage());
    }

    /**
     * Spring Security 未认证拦截点（401 -> ApiResult）
     */
    @Override
    public void commence(HttpServletRequest request,
                           HttpServletResponse response,
                           AuthenticationException authException) throws java.io.IOException {
        response.setContentType("application/json;charset=UTF-8");
        // 统一响应结构：保持 HTTP 200，只在 ApiResult.code 中体现 401
        response.setStatus(HttpServletResponse.SC_OK);

        ApiResult<Void> result = ApiResult.error(ResultCode.UNAUTHORIZED.getCode(), ResultCode.UNAUTHORIZED.getMessage());
        response.getWriter().write(objectMapper.writeValueAsString(result));
    }

    /**
     * Spring Security 无权限拦截点（403 -> ApiResult）
     */
    @Override
    public void handle(HttpServletRequest request,
                       HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws java.io.IOException {
        response.setContentType("application/json;charset=UTF-8");
        // 统一响应结构：保持 HTTP 200，只在 ApiResult.code 中体现 403
        response.setStatus(HttpServletResponse.SC_OK);

        ApiResult<Void> result = ApiResult.error(ResultCode.FORBIDDEN.getCode(), ResultCode.FORBIDDEN.getMessage());
        response.getWriter().write(objectMapper.writeValueAsString(result));
    }
}
