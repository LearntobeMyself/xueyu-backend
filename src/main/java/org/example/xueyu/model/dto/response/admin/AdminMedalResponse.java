package org.example.xueyu.model.dto.response.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Schema(description = "管理员发放勋章响应体")
public class AdminMedalResponse {

    @Schema(description = "勋章分配记录ID", example = "3001")
    private Long medalAssignId;

    @Schema(description = "勋章名称", example = "每日坚持者")
    private String medalName;

    @Schema(description = "发放时间", example = "2024-03-28 11:45:00")
    private LocalDateTime assignTime;
}
