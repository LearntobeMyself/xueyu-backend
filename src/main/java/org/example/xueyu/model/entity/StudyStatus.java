package org.example.xueyu.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学习状态动态表（社交页"我正在学..."）
 */
@Data
@TableName("study_status")
@Schema(description = "学习状态实体")
public class StudyStatus {

    @TableId(type = IdType.AUTO)
    @Schema(description = "状态ID", example = "1")
    private Long id;

    @Schema(description = "发布人用户ID（13位学号）", example = "2024091204005")
    private String personId;

    @Schema(description = "状态内容", example = "正在刷高数题")
    private String status;

    @Schema(description = "学习地点（自习室名称）", example = "静音自习室")
    private String studyRoom;

    @Schema(description = "座位号", example = "E区-01")
    private String seatNumber;

    @Schema(description = "点赞数", example = "5")
    private Integer likeCount;

    @Schema(description = "审核状态：PENDING/APPROVED/REJECTED", example = "APPROVED")
    private String auditStatus;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
