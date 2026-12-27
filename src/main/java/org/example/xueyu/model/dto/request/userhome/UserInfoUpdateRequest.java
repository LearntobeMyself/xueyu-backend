package org.example.xueyu.model.dto.request.userhome;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 修改用户个人信息请求体（仅手机号）
 */
@Data
@Schema(description = "修改用户个人信息请求体")
public class UserInfoUpdateRequest {

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    @Schema(description = "11位有效手机号", example = "13800138001", requiredMode = Schema.RequiredMode.REQUIRED)
    private String phone;
}