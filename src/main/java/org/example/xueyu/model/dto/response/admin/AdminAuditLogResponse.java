package org.example.xueyu.model.dto.response.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 后台审计日志响应体
 */
@Data
@Schema(description = "后台审计日志响应体")
public class AdminAuditLogResponse {

    @Schema(description = "日志ID", example = "1")
    private Long auditId;

    @Schema(description = "操作人学号", example = "2024091204007")
    private String operatorPersonId;

    @Schema(description = "操作人姓名", example = "王五")
    private String operatorName;

    @Schema(description = "操作类型", example = "CREDIT_UPDATE")
    private String action;

    @Schema(description = "操作对象类型", example = "USER")
    private String targetType;

    @Schema(description = "操作对象ID", example = "2024091204005")
    private String targetId;

    @Schema(description = "操作详情", example = "{\"changeScore\":-5}")
    private String detail;

    @Schema(description = "操作时间", example = "2026-09-22T10:30:00")
    private LocalDateTime createTime;
}
