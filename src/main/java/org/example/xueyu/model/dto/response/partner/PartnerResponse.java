package org.example.xueyu.model.dto.response.partner;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 发送伙伴请求响应体
 */
@Data
@Schema(description = "发送伙伴请求响应体")
public class PartnerResponse {

    @Schema(description = "请求ID", example = "2001")
    private Long requestId;

    @Schema(description = "目标用户ID", example = "2024091204006")
    private String targetPersonId;

    @Schema(description = "请求状态：PENDING", example = "PENDING")
    private String status;

    @Schema(description = "创建时间", example = "2024-03-28T10:15:00")
    private LocalDateTime createTime;
}