package org.example.xueyu.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 用户核心表
 */
@Data
@TableName("user")
@Schema(description = "用户实体")
public class User {

    @TableId(type = IdType.AUTO)
    @Schema(description = "用户主键ID", example = "1")
    private Long id;

    @Schema(description = "13位数字用户标识", example = "2024091204005")
    private String personId;

    @Schema(description = "真实姓名（2-20位中文/字母）", example = "张三")
    private String realName;

    @Schema(description = "头像URL", example = "/api/uploads/avatar_1.png")
    private String avatar;

    @Schema(description = "Bcrypt加密后的密码")
    private String password;

    @Schema(description = "11位手机号", example = "13800138000")
    private String phone;

    @Schema(description = "用户角色：普通用户/管理员/超级管理员", example = "普通用户")
    private String role;

    @Schema(description = "信用分（初始100）", example = "100")
    private Integer creditScore;

    @Schema(description = "注册时间")
    private LocalDateTime registerTime;

    @Schema(description = "偏好自习室类型（JSON数组：[\"SILENT\",\"COMPUTER\"]）", example = "[\"SILENT\",\"COMPUTER\"]")
    private String roomTypes;

    @Schema(description = "偏好座位属性（JSON数组：[\"hasPower\",\"hasWindow\"]）", example = "[\"hasPower\",\"hasWindow\"]")
    private String seatFeatures;

    @Schema(description = "是否避开高峰时段：0=否，1=是", example = "0")
    private Integer avoidPeakHours;

    @Schema(description = "单次预约最长时长（小时，1-6）", example = "4")
    private Integer maxReserveDuration;

    @Schema(description = "当前赛季名称", example = "2024春季赛季")
    private String seasonName;

    @Schema(description = "赛季个人积分", example = "0")
    private Integer personalPoints;

    @Schema(description = "总学习时长（小时）", example = "0.0")
    private BigDecimal totalStudyTime;

    @Schema(description = "总番茄钟数量", example = "0")
    private Integer totalPomodoro;

    @Schema(description = "总学习天数", example = "0")
    private Integer totalStudyDay;

    @Schema(description = "总待办任务数", example = "0")
    private Integer totalTodo;

    @Schema(description = "连续打卡天数", example = "0")
    private Integer consecutiveDays;
}