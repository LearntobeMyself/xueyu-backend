package org.example.xueyu.model.dto.response.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 后台用户响应体（不含密码）
 */
@Data
@Schema(description = "后台用户响应体")
public class AdminUserResponse {

    @Schema(description = "用户ID", example = "1")
    private Long userId;

    @Schema(description = "学号", example = "2024091204005")
    private String personId;

    @Schema(description = "真实姓名", example = "张三")
    private String realName;

    @Schema(description = "手机号", example = "13800138000")
    private String phone;

    @Schema(description = "角色：普通用户/管理员/超级管理员", example = "普通用户")
    private String role;

    @Schema(description = "信用分", example = "100")
    private Integer creditScore;

    @Schema(description = "注册时间", example = "2023-09-01T10:30:00")
    private LocalDateTime registerTime;

    @Schema(description = "总学习时长（小时）", example = "2.5")
    private BigDecimal totalStudyTime;

    @Schema(description = "总番茄钟数", example = "6")
    private Integer totalPomodoro;

    @Schema(description = "赛季积分", example = "1250")
    private Integer personalPoints;

    @Schema(description = "当前赛季", example = "2024春季赛季")
    private String seasonName;
}
