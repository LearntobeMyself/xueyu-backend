package org.example.xueyu.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 后台操作审计日志表（管理员所有写操作都会记录）
 */
@Data
@TableName("admin_audit_log")
@Schema(description = "后台审计日志实体")
public class AdminAuditLog {

    @TableId(type = IdType.AUTO)
    @Schema(description = "日志ID", example = "1")
    private Long id;

    @Schema(description = "操作人学号", example = "2024091204007")
    private String operatorPersonId;

    @Schema(description = "操作人姓名", example = "王五")
    private String operatorName;

    @Schema(description = "操作类型：CREDIT_UPDATE/ROOM_CREATE/SEAT_STATUS/RESERVATION_CANCEL等", example = "CREDIT_UPDATE")
    private String action;

    @Schema(description = "操作对象类型：USER/ROOM/SEAT/RESERVATION/ANNOUNCEMENT/MEDAL/SEASON", example = "USER")
    private String targetType;

    @Schema(description = "操作对象ID", example = "2024091204005")
    private String targetId;

    @Schema(description = "操作详情（JSON或文本）", example = "{\"changeScore\":-5,\"reason\":\"预约爽约\"}")
    private String detail;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "操作时间")
    private LocalDateTime createTime;
}
