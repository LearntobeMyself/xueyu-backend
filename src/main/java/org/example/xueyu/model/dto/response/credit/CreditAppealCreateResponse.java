package org.example.xueyu.model.dto.response.credit;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "提交信用申诉响应")
public class CreditAppealCreateResponse {

    @Schema(description = "申诉ID", example = "9001")
    private Long appealId;

    @Schema(description = "申诉状态", example = "PENDING")
    private String status;
}
