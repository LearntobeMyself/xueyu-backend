package org.example.xueyu.model.dto.request.credit;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "提交信用申诉请求")
public class CreditAppealCreateRequest {

    @NotNull(message = "信用记录ID不能为空")
    @Schema(description = "信用流水ID", example = "101")
    private Long creditRecordId;

    @NotBlank(message = "申诉原因不能为空")
    @Size(max = 500, message = "申诉原因不能超过500字")
    @Schema(description = "申诉原因", example = "实际已到场但未成功签到")
    private String reason;
}
