package org.example.xueyu.model.dto.request.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "赛季更新请求体")
public class SeasonUpdateRequest {

    @NotBlank(message = "赛季名称不能为空")
    @Schema(description = "新赛季名称", example = "2024夏季赛季", requiredMode = Schema.RequiredMode.REQUIRED)
    private String seasonName;

    @NotNull(message = "是否清空积分标识不能为空")
    @Schema(description = "是否清空所有用户积分", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
    private Boolean resetPoints;
}
