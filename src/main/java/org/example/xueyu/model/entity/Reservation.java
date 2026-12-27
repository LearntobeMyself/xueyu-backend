package org.example.xueyu.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 座位预约表
 */
@Data
@TableName("reservation")
@Schema(description = "预约实体")
public class Reservation {

    @TableId(type = IdType.AUTO)
    @Schema(description = "预约记录ID", example = "1")
    private Long id;

    @Schema(description = "座位ID", example = "1")
    private Integer seatId;

    @Schema(description = "预约发起人ID（13位数字）", example = "2024091204005")
    private String personId;

    @Schema(description = "预约日期（仅限今日/明日）", example = "2025-04-04")
    private LocalDate reserveDate;

    @Schema(description = "预约开始时间（08:00-22:00）", example = "09:00")
    private LocalTime startTime;

    @Schema(description = "预约结束时间（08:00-22:00）", example = "12:00")
    private LocalTime endTime;

    @Schema(description = "预约状态：未开始/进行中/已结束/已取消", example = "未开始")
    private String status;

    @Schema(description = "预约参与人列表（JSON数组：[\"2024091204005\",\"2024091204006\"]）", example = "[\"2024091204005\",\"2024091204006\"]")
    private String userList;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "签到时间")
    private LocalDateTime checkInTime;

    @Schema(description = "签退时间")
    private LocalDateTime checkOutTime;
}