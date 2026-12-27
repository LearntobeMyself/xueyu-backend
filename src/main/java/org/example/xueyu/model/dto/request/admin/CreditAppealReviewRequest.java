package org.example.xueyu.model.dto.request.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "审核信用申诉请求")
public class CreditAppealReviewRequest {

    @NotNull(message = "审核结果不能为空")
    @Schema(description = "是否通过", example = "true")
    private Boolean approved;

    @Size(max = 500, message = "审核备注不能超过500字")
    @Schema(description = "审核备注", example = "签到设备异常，申诉通过")
    private String remark;
}
