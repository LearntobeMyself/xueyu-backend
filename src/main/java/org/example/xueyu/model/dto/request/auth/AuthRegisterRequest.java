package org.example.xueyu.model.dto.request.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 用户注册请求体
 */
@Data
@Schema(description = "用户注册请求体")
public class AuthRegisterRequest {

    //TODO 设计一个完美的正则表达式来匹配学号的特征
    @NotBlank(message = "学号/工号不能为空")
    @Pattern(regexp = "^\\d{13}$", message = "学号/工号必须为13位纯数字")
    @Schema(description = "学号/工号，13位纯数字，全局唯一", example = "2024091204005", requiredMode = Schema.RequiredMode.REQUIRED)
    private String personId;

    @NotBlank(message = "真实姓名不能为空")
    @Size(min = 2, max = 20, message = "真实姓名长度必须在2-20位之间")
    @Pattern(regexp = "^[\\u4e00-\\u9fa5a-zA-Z]+$", message = "真实姓名只能包含中文或字母")
    @Schema(description = "真实姓名，2-20位中文/字母", example = "张三", requiredMode = Schema.RequiredMode.REQUIRED)
    private String realName;

    @NotBlank(message = "密码不能为空")
    @Size(min = 8, max = 20, message = "密码长度必须在8-20位之间")
    @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)[a-zA-Z\\d]{8,20}$", 
             message = "密码必须包含大小写字母和数字")
    @Schema(description = "密码，8-20位，需包含大小写字母+数字", example = "SecurePass123", requiredMode = Schema.RequiredMode.REQUIRED)
    private String password;

    @NotBlank(message = "确认密码不能为空")
    @Schema(description = "确认密码，必须与密码一致", example = "SecurePass123", requiredMode = Schema.RequiredMode.REQUIRED)
    private String confirmPassword;

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    @Schema(description = "手机号，11位有效手机号", example = "13800138000", requiredMode = Schema.RequiredMode.REQUIRED)
    private String phone;
}