package org.example.xueyu.model.dto.request.userhome;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改登录密码请求体
 */
@Data
@Schema(description = "修改登录密码请求体")
public class UserPasswordUpdateRequest {

    @NotBlank(message = "旧密码不能为空")
    @Size(min = 8, max = 20, message = "旧密码长度必须在8-20位之间")
    @Schema(description = "旧密码", example = "OldPass123", requiredMode = Schema.RequiredMode.REQUIRED)
    private String oldPassword;

    @NotBlank(message = "新密码不能为空")
    @Size(min = 8, max = 20, message = "新密码长度必须在8-20位之间")
    @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,20}$", 
             message = "新密码必须包含大小写字母和数字")
    @Schema(description = "新密码，8-20位，需包含大小写字母+数字", 
            example = "NewPass123", 
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String newPassword;

    @NotBlank(message = "确认密码不能为空")
    @Schema(description = "确认新密码，必须与新密码一致", 
            example = "NewPass123", 
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String confirmNewPassword;
}