package org.example.xueyu.model.dto.response.partner;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 处理互促学习伙伴请求响应体
 */
@Data
@Schema(description = "处理互促学习伙伴请求响应体")
public class PartnerStatusResponse {

    @Schema(description = "伙伴关系ID", example = "3001")
    private Long partnerId;

    @Schema(description = "请求状态：ACCEPTED/REJECTED", example = "ACCEPTED")
    private String status;

    @Schema(description = "处理时间", example = "2024-03-28T10:30:00")
    private LocalDateTime updateTime;
}