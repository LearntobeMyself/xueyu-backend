package org.example.xueyu.model.dto.request.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "管理员发放勋章请求体")
public class AdminMedalRequest {

    @NotBlank(message = "用户ID不能为空")
    @Schema(description = "用户ID", example = "2024091204005", requiredMode = Schema.RequiredMode.REQUIRED)
    private String personId;

    @NotNull(message = "勋章ID不能为空")
    @Schema(description = "勋章ID", example = "101", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long medalId;

    @NotBlank(message = "发放原因不能为空")
    @Schema(description = "发放原因", example = "连续30天打卡", requiredMode = Schema.RequiredMode.REQUIRED)
    private String reason;
}
